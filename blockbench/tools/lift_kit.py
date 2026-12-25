"""Pixel painters and model packing for the Conveyor Lift visuals.

One texel is one model unit. Every face gets a tile painted for its size, seen from outside the
block (u to the right, v down). The three casings share the same layout, so a casing is only a
texture swap on the same model.
"""
from __future__ import annotations

import base64
import io
import math
import uuid
from dataclasses import dataclass, field

import numpy as np
from PIL import Image


def _ramp(text):
    return [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in text.split()]


# Material ramps, dark to light, matched to the ones Create uses for the same materials.
RAMPS = {
    'andesite': _ramp('404543 505351 60635f 707570 828784 8f9691 9aa49d a8b3ab b4c1b8'),
    'iron': _ramp('2b2b2e 353438 3f3e42 494848 595858 676161 757171 8d8b8b 989797'),
    'brass': _ramp('592424 724731 9e6947 bf8e55 cea05a e4b763 f7cb6c fbdc7d ffeb8c'),
    'spruce': _ramp('553a1f 5a4424 614b2e 70522e 7a5a34 82613a 886539'),
    'dark_oak': _ramp('291a0c 301e0e 3a2411 442b15 492f17 4f3218 53381a 5a3e1e'),
    'rubber': _ramp('111111 191920 1e1e22 26262a 2f2f33 38373b 444444 4f4f4f'),
    'steel': _ramp('5a5d5a 707570 8f9691 a8b3ab c3cdc5 dbe3dc'),
    'glass': _ramp('8bc1cd a8d0d9 d0eae9'),
}

# casing -> (trim, post, panel)
CASINGS = {
    'default': ('andesite', 'iron', 'iron'),
    'andesite': ('andesite', 'andesite', 'spruce'),
    'brass': ('brass', 'brass', 'dark_oak'),
}


def noise(x, y, seed=0):
    h = (x * 374761393 + y * 668265263 + seed * 2246822519) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


class Tile:
    """RGBA tile addressed by ramp steps, so every pixel stays on a palette."""

    def __init__(self, w, h, seed=0):
        self.w, self.h, self.seed = w, h, seed
        self.px = np.zeros((h, w, 4), dtype=np.uint8)

    def put(self, x, y, mat, step):
        if 0 <= x < self.w and 0 <= y < self.h:
            ramp = RAMPS[mat]
            self.px[y, x] = (*ramp[max(0, min(len(ramp) - 1, int(round(step))))], 255)

    def fill(self, mat, fn, x0=0, y0=0, x1=None, y1=None):
        for y in range(y0, self.h if y1 is None else y1):
            for x in range(x0, self.w if x1 is None else x1):
                self.put(x, y, mat, fn(x, y))

    def grain(self, x, y, up=.80, down=.16):
        n = noise(x, y, self.seed)
        return 1 if n > up else -1 if n < down else 0


# ------------------------------------------------------------------------------------- painters
def p_trim(t, mats, **_):
    """Cast frame: lit upper left edge, shaded lower right edge."""
    m = mats[0]
    w, h = t.w, t.h
    if h <= 2 and w > 2:
        for x in range(w):
            end = x in (0, w - 1)
            t.put(x, 0, m, 6 + t.grain(x, 0) - 2 * end)
            if h == 2:
                t.put(x, 1, m, 3 + t.grain(x, 1, .88, .2) - end)
    elif w <= 2 and h > 2:
        for y in range(h):
            end = y == h - 1
            t.put(0, y, m, 6 + t.grain(0, y) - 2 * end + (y == 0))
            if w == 2:
                t.put(1, y, m, 3 + t.grain(1, y, .88, .2) - end)
    else:
        def step(x, y):
            if x == w - 1 or y == h - 1:
                return 2 + (t.grain(x, y) > 0)
            if x == 0 or y == 0:
                return 6 + t.grain(x, y)
            return 4 + t.grain(x, y)
        t.fill(m, step)


def p_trim_dark(t, mats, **_):
    """Trim faces that look down or into the shaft."""
    t.fill(mats[0], lambda x, y: 2 + (t.grain(x, y) > 0) - (y == t.h - 1))


def p_post(t, mats, **_):
    """Corner post: bright outer arris, dark return."""
    m = mats[1]
    for y in range(t.h):
        for x in range(t.w):
            t.put(x, y, m, (6 if x == 0 else 3) + t.grain(x, y, .82, .2))


def p_post_m(t, mats, **_):
    p_post(t, mats)
    t.px = t.px[:, ::-1].copy()


def p_beam(t, mats, **_):
    """Outer face of a track: framed channel with a bolt every half block."""
    m, w = mats[1], t.w
    for y in range(t.h):
        for x in range(w):
            if x == 0:
                step = 6 + t.grain(x, y, .82, .2)
            elif x == w - 1:
                step = 2 + (t.grain(x, y) > 0)
            elif x == 1:
                step = 2
            else:
                step = 4 + t.grain(x, y, .8, .2)
            t.put(x, y, m, step)
        if y % 8 == 3 and t.h - y > 1:
            t.put(w // 2, y, 'steel', 4)
            t.put(w // 2, y + 1, m, 1)


def p_beam_m(t, mats, **_):
    p_beam(t, mats)
    t.px = t.px[:, ::-1].copy()


def p_channel(t, mats, **_):
    """Shadowed bed of the track, behind the pins."""
    t.fill('rubber', lambda x, y: 1 + (noise(x, y, 5) > .8))


def p_guide(t, mats, **_):
    """Polished steel the pins run on, worn along its length."""
    if t.h >= t.w:
        t.fill('steel', lambda x, y: 3 - 2 * (x == t.w - 1 and t.w > 1) + (noise(x, y // 2, 7) > .8)
               - (noise(x, y // 3, 9) > .82))
    else:
        t.fill('steel', lambda x, y: 3 - 2 * (y == t.h - 1 and t.h > 1) + (noise(x // 2, y, 7) > .8))


def _plate(t, mats, x0, y0, x1, y1):
    """Closed wall infill: pressed iron, or the casing's planks."""
    m = mats[2]
    w, h = x1 - x0, y1 - y0

    if m == 'iron':
        def step(x, y):
            u, v = x - x0, y - y0
            if v == 0 or u in (0, w - 1):
                return 1
            if v == h - 1:
                return 2
            if u in (1, w - 2) and v in (1, h - 2) and h > 5:
                return 7
            if v == 1:
                return 5 + (t.grain(x, y) > 0)
            mid = 1 - abs((u + .5) / w - .5) * 2
            return 2.6 + 1.7 * mid * (1 - .45 * v / h) + .7 * t.grain(x // 2, y, .72, .24)
        t.fill(m, step, x0, y0, x1, y1)
    elif m == 'spruce':
        def step(x, y):
            u, v = x - x0, y - y0
            if v in (0, h - 1) or u in (0, w - 1):
                return 0
            if u % 3 == 0:
                return 1
            return 4 + (u % 3 == 1) + 1.2 * t.grain(x, y // 2, .7, .3)
        t.fill(m, step, x0, y0, x1, y1)
    else:
        def step(x, y):
            u, v = x - x0, y - y0
            if v in (0, h - 1) or u in (0, w - 1):
                return 1
            if v % 3 == 0:
                return 2
            return 5 + (v % 3 == 1) + 1.2 * t.grain(x // 2, y, .7, .3)
        t.fill(m, step, x0, y0, x1, y1)


def p_panel(t, mats, **_):
    _plate(t, mats, 0, 0, t.w, t.h)


def p_panel_collar(t, mats, **_):
    """Column wall whose first two rows sit behind the collar."""
    t.fill('rubber', lambda x, y: 2, 0, 0, t.w, 2)
    _plate(t, mats, 0, 2, t.w, t.h)


def p_window(t, mats, **_):
    """Column window: one pixel of frame, then the pale glass edge used by Create's Chute."""
    w, h, top = t.w, t.h, 2
    frame, tone = (mats[2], 2) if mats[2] == 'iron' else (mats[2], 1)
    t.fill('rubber', lambda x, y: 2, 0, 0, w, top)
    for y in range(top, h):
        for x in range(w):
            edge = min(x, w - 1 - x, y - top, h - 1 - y)
            if edge == 0:
                t.put(x, y, frame, tone + (y == h - 1) * 2 + (t.grain(x, y) > 0))
            elif edge == 1:
                corner = x in (1, w - 2) and y in (top + 1, h - 2)
                lit = y == top + 1 or x == w - 2
                t.put(x, y, 'glass', 1 if corner else 2 if lit and noise(x, y, 3) > .25 else 0 if not lit else 1)
    for x, y in ((3, top + 4), (4, top + 3), (3, top + 5), (4, top + 4), (5, top + 3)):
        if x < w - 2:
            t.put(x, y, 'glass', 2 if (x + y) % 2 else 1)


def _slot(t):
    """Open slot of the return duct, as x0, y0, x1, y1."""
    return t.w // 2 - 2, 5, t.w // 2 + 2, t.h - 2


def p_duct(t, mats, **_):
    """Back cover of the return run: ribbed plate with a slot that shows the trays coming back."""
    p_panel_collar(t, mats)
    x0, y0, x1, y1 = _slot(t)
    for y in range(y0 - 1, y1 + 1):
        for x in range(x0 - 1, x1 + 1):
            t.put(x, y, mats[0], 6 if y == y0 - 1 or x == x0 - 1 else 3)
    t.px[y0:y1, x0:x1] = 0


def p_duct_in(t, mats, **_):
    p_inner(t, mats)
    x0, y0, x1, y1 = _slot(t)
    t.px[y0:y1, x0:x1] = 0


def p_inner(t, mats, **_):
    """Unlit interior."""
    t.fill('iron', lambda x, y: 1.4 - 1.4 * (y / max(1, t.h - 1)) + (noise(x, y, 5) > .86))


def p_pit(t, mats, **_):
    t.fill('rubber', lambda x, y: 0 if 1 < x < t.w - 2 and 1 < y < t.h - 2 else 2)


def p_rubber(t, mats, **_):
    """Ribbed seal around the mouths."""
    if t.w >= t.h:
        t.fill('rubber', lambda x, y: (5 if y == 0 else 3) - 2 * (x % 3 == 2))
    else:
        t.fill('rubber', lambda x, y: (4 if x == 0 else 3) - 2 * (y % 3 == 2))


def p_flap(t, mats, **_):
    def step(x, y):
        if y == t.h - 1:
            return 3
        return (6 if x == 0 else 5 if x < t.w - 1 else 3) - (y == 0) * 2 + (t.grain(x, y) > 0)
    t.fill('rubber', step)


def p_jamb(t, mats, **_):
    """Mouth jamb seen from the front: trim outside, seal inside."""
    for y in range(t.h):
        t.put(0, y, mats[0], 6 + t.grain(0, y) + (y == 0))
        t.put(1, y, 'rubber', 4 - 2 * (y % 3 == 2))


def p_jamb_m(t, mats, **_):
    p_jamb(t, mats)
    t.px = t.px[:, ::-1].copy()


def p_lintel(t, mats, **_):
    """Mouth lintel: bright trim over the seal."""
    for x in range(t.w):
        end = x in (0, t.w - 1)
        t.put(x, 0, mats[0], 7 + t.grain(x, 0) - 2 * end)
        if 2 <= x < t.w - 2:
            t.put(x, 1, 'rubber', 4 - 2 * (x % 3 == 1))
        else:
            t.put(x, 1, mats[0], 4 - end)


def p_bearing(t, mats, **_):
    """Dark bore behind the shaft, with an iron lip."""
    w, h = t.w, t.h

    def step(x, y):
        edge = min(x, y, w - 1 - x, h - 1 - y)
        return 0 if edge else 3
    t.fill('rubber', step)
    for x, y in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)):
        t.put(x, y, 'iron', 4)


def p_side(t, mats, **_):
    """Base side wall: infill with the shaft bore centred at (6, 5)."""
    _plate(t, mats, 0, 0, t.w, t.h)
    bore = Tile(6, 6)
    p_bearing(bore, mats)
    t.px[2:8, 3:9] = bore.px


def p_brace(t, mats, **_):
    """Side of a closed head: dark infill crossed by two cast braces."""
    w, h = t.w, t.h
    t.fill(mats[2], lambda x, y: 1 if min(x, y, w - 1 - x, h - 1 - y) == 0 else 2 + (t.grain(x, y, .85, 0) > 0))
    size = min(w, h) - 2
    top = (h - size) // 2
    line = [1 + round(i * (w - 3) / (size - 1)) for i in range(size)]
    for xs in ([w - 1 - x for x in line], line):
        for i, x in enumerate(xs):
            t.put(x, top + i, mats[0], 6)
            if i + 1 < size:
                t.put(x, top + i + 1, mats[0], 3)
        for i, x in enumerate(xs):
            t.put(x, top + i, mats[0], 6)


def p_roof(t, mats, **_):
    """Head cover: trim border, recessed infill."""
    p_trim(t, mats)
    _plate(t, mats, 2, 2, t.w - 2, t.h - 2)


def p_hatch(t, mats, **_):
    """Service plate on the head."""
    p_trim(t, mats)
    for x, y in ((1, 1), (t.w - 2, 1), (1, t.h - 2), (t.w - 2, t.h - 2)):
        t.put(x, y, 'iron', 2)
    for y in (2, t.h - 3):
        for x in range(2, t.w - 2):
            t.put(x, y, 'rubber', 2)


def p_under(t, mats, **_):
    t.fill('iron', lambda x, y: 2 + t.grain(x, y) - (min(x, y, t.w - 1 - x, t.h - 1 - y) == 0))


def p_shelf_frame(t, mats, **_):
    def step(x, y):
        return (6 if y == 0 else 3) + t.grain(x, y) * .8 - (x == t.w - 1)
    t.fill('iron', step)


def p_shelf_bed(t, mats, **_):
    t.fill('iron', lambda x, y: 1 - (noise(x, y, 11) > .7))


def p_shelf_under(t, mats, **_):
    """Underside, read through the side windows and while the shelf is folded."""
    w, h = t.w, t.h

    def step(x, y):
        edge = min(x, y, w - 1 - x, h - 1 - y)
        if edge == 0:
            return 5 + t.grain(x, y)
        if x == y or x == w - 1 - y:
            return 5
        return 2 + (t.grain(x, y) > 0)
    t.fill('iron', step)


def p_roller(t, mats, **_):
    def step(x, y):
        if x in (0, t.w - 1):
            return 1
        return 4 + (noise(x, 0, 13) > .6) - (noise(x, 0, 17) > .75) - 1.6 * (y > 0)
    t.fill('steel', step)


def p_pin_steel(t, mats, **_):
    t.fill('steel', lambda x, y: 3 - (x > 0) - (y > 0))


def p_glass(t, mats, **_):
    """Miniature window: only the lit edge."""
    for y in range(t.h):
        for x in range(t.w):
            if min(x, y, t.w - 1 - x, t.h - 1 - y) == 0:
                t.put(x, y, 'glass', 2 if y == 0 or x == t.w - 1 else 0)
    t.put(1, 2, 'glass', 2)
    t.put(2, 1, 'glass', 1)


def p_pin(t, mats, **_):
    t.fill('brass', lambda x, y: 7 - 2 * (x > 0) - 2 * (y > 0))


PAINT = {k[2:]: v for k, v in list(globals().items()) if k.startswith('p_')}


# ------------------------------------------------------------------------------------- geometry
SIDES = ('north', 'east', 'south', 'west', 'up', 'down')


def face_size(side, a, b):
    d = [b[i] - a[i] for i in range(3)]
    return (d[0], d[1]) if side in ('north', 'south') else (d[2], d[1]) if side in ('east', 'west') else (d[0], d[2])


@dataclass
class Box:
    name: str
    a: tuple
    b: tuple
    faces: dict

    def moved(self, dx, dy, dz):
        d = (dx, dy, dz)
        return Box(self.name, tuple(p + q for p, q in zip(self.a, d)), tuple(p + q for p, q in zip(self.b, d)), self.faces)


def box(name, a, b, kind, drop='', **over):
    """One cube. kind paints every side, over replaces single sides, drop removes sides."""
    faces = {s: over.get(s, kind) for s in SIDES if s not in drop.split()}
    return Box(name, tuple(a), tuple(b), {s: k for s, k in faces.items() if k})


MIRROR = {'post': 'post_m', 'beam': 'beam_m', 'jamb': 'jamb_m'}
MIRROR.update({v: k for k, v in MIRROR.items()})


def pair(name, a, b, kind, drop='', **over):
    """A west side cube and its mirror image on the east side."""
    west = box(name + '_w', a, b, kind, drop, **over)
    swap = {'east': 'west', 'west': 'east'}
    return [west, Box(name + '_e', (16 - b[0], *a[1:]), (16 - a[0], *b[1:]),
                      {swap.get(s, s): MIRROR.get(k, k) for s, k in west.faces.items()})]


@dataclass
class Sheet:
    """Texture sheet. Faces with the same paint and size share a tile."""
    size: int
    tiles: dict = field(default_factory=dict)
    order: list = field(default_factory=list)

    def use(self, kind, w, h):
        key = (kind, max(1, math.ceil(w - 1e-6)), max(1, math.ceil(h - 1e-6)))
        if key not in self.tiles:
            self.tiles[key] = None
            self.order.append(key)
        return key

    def pack(self):
        """First free spot, larger tiles first. Returns the share of the sheet in use."""
        taken = np.zeros((self.size, self.size), dtype=bool)
        for key in sorted(self.order, key=lambda k: (-max(k[1:]), -k[1] * k[2], k)):
            _, w, h = key
            spot = next(((x, y) for y in range(self.size - h + 1) for x in range(self.size - w + 1)
                         if not taken[y:y + h, x:x + w].any()), None)
            if spot is None:
                raise ValueError(f'texture sheet {self.size} is full at {key}')
            x, y = self.tiles[key] = spot
            taken[y:y + h, x:x + w] = True
        return f'{taken.mean():.0%}'

    def paint(self, casing):
        img = np.zeros((self.size, self.size, 4), dtype=np.uint8)
        for i, key in enumerate(self.order):
            kind, w, h = key
            tile = Tile(w, h, seed=i + 1)
            PAINT[kind](tile, CASINGS[casing])
            x, y = self.tiles[key]
            img[y:y + h, x:x + w] = tile.px
        return Image.fromarray(img, 'RGBA')

    def uv(self, kind, side, a, b):
        w, h = face_size(side, a, b)
        x, y = self.tiles[self.use(kind, w, h)]
        return [x, y, x + w, y + h]


def register(sheet, boxes):
    for bx in boxes:
        for side, kind in bx.faces.items():
            sheet.use(kind, *face_size(side, bx.a, bx.b))


def _n(v):
    v = round(v, 4)
    return int(v) if v == int(v) else v


def java_model(sheet, boxes, texture, **extra):
    k = 16 / sheet.size
    return {
        'credit': 'Create: Conveyor Lift, generated by blockbench/tools/build_conveyor_lift.py',
        'parent': 'block/block', **extra,
        'textures': {'0': texture, 'particle': texture},
        'elements': [{
            'name': bx.name, 'from': [_n(v) for v in bx.a], 'to': [_n(v) for v in bx.b],
            'faces': {s: {'uv': [_n(v * k) for v in sheet.uv(kind, s, bx.a, bx.b)], 'texture': '#0'}
                      for s, kind in bx.faces.items()},
        } for bx in boxes],
    }


def data_url(img):
    buf = io.BytesIO()
    img.save(buf, 'PNG', optimize=True)
    return 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()


def uid(*parts):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, 'create_conveyor_lift/' + '/'.join(map(str, parts))))


def bbmodel(name, sheet, boxes, img, origin=(8, 8, 8)):
    elements = [{
        'name': bx.name, 'type': 'cube', 'uuid': uid(name, i), 'from': list(bx.a), 'to': list(bx.b),
        'origin': list(origin), 'autouv': 0, 'color': i % 8,
        'faces': {s: {'uv': sheet.uv(bx.faces[s], s, bx.a, bx.b), 'texture': 0} if s in bx.faces
                  else {'uv': [0, 0, 0, 0], 'texture': None} for s in SIDES},
    } for i, bx in enumerate(boxes)]
    return {
        'meta': {'format_version': '4.10', 'model_format': 'java_block', 'box_uv': False},
        'name': name, 'ambientocclusion': True, 'resolution': {'width': sheet.size, 'height': sheet.size},
        'elements': elements,
        'outliner': [{'name': name, 'uuid': uid(name, 'root'), 'origin': list(origin), 'rotation': [0, 0, 0],
                      'isOpen': True, 'children': [e['uuid'] for e in elements]}],
        'textures': [{'name': name + '.png', 'id': '0', 'uuid': uid(name, 'tex'), 'source': data_url(img),
                      'width': sheet.size, 'height': sheet.size, 'uv_width': sheet.size, 'uv_height': sheet.size,
                      'particle': True, 'mode': 'bitmap', 'saved': False}],
    }
