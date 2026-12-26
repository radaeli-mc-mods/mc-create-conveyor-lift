"""Open lift: a boarded column between two closed cabinets, trays of industrial iron with a rubber mat.

The cabinets hide the trays while they turn at both ends. Whole units everywhere, except on the parts
that hang from the tray hinge. build_conveyor_lift.py exports what is listed at the end of this file.
"""
from __future__ import annotations

from lift_kit import Style, box, pair


def _ramp(text):
    return [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in text.split()]


# Ramps of the shared visual guide, dark to light. Both frame ramps have nine steps with the same role in each.
RAMPS = {
    'andesite': _ramp('404543 505351 60635f 686c68 707570 828784 8f9691 9aa49d a8b3ab'),
    'iron': _ramp('353438 3f3e42 444444 494848 4f4f4f 595858 676161 757171 8d8b8b'),
    'brass': _ramp('592424 724731 9e6947 9e6947 bf8e55 cea05a e4b763 f7cb6c ffeb8c'),
    'wood': _ramp('553a1f 5a4424 614b2e 70522e 7a5a34 82613a 886539'),
    'dark_wood': _ramp('301e0e 3a2411 442b15 4f3118 53381a 5a3e1e'),
    'rubber': _ramp('181714 23201d 2c2924 312d27 39342c 423a2b 514a3d 646055'),     # tones of Create's Belt
    'metal': _ramp('2b2b2b 353535 3b3b3c 464647 4a4a4b 525255'),
}
# frame: base and head trim. panel: base and head infill. skin/skin_frame: the part a casing covers.
KEYS = ('frame', 'panel', 'skin_frame', 'skin')
CASINGS = {
    'default': dict(zip(KEYS, ('andesite', 'wood', 'andesite', 'iron'))),
    'andesite': dict(zip(KEYS, ('andesite', 'wood', 'andesite', 'wood'))),
    'brass': dict(zip(KEYS, ('brass', 'dark_wood', 'brass', 'dark_wood'))),
}


# ------------------------------------------------------------------------------------- painters
# Light comes from the upper left. Wear is a fixed pattern of short runs, so a texture never changes by itself.
WEAR = (0, 0, 1, 0, -1, 0, 0, 1, 1, 0, 0, -1, 0, 1, 0, 0, -1, -1, 0)
GRAIN = (0, 0, 1, 1, 0, 0, -1, -1, 0, 1, 0, 0, 0, -1, 0, 1, 1, 0, -1)


def wear(i, lane=0):
    return WEAR[(i + 7 * lane) % len(WEAR)]


def bevel(t, mat, x0, y0, x1, y1, sides='nesw'):
    """Two pixel casing frame: dark arris outside, and a lip that catches the light on the upper left."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            d = {'n': y - y0, 's': y1 - 1 - y, 'w': x - x0, 'e': x1 - 1 - x}
            near = min((d[s], 'nwse'.index(s), s) for s in sides)
            lit, run = near[2] in 'nw', x if near[2] in 'ns' else y
            if near[0] == 0:
                corner = sum(d[s] == 0 for s in sides) > 1
                dent = wear(run, 1) > 0 and run % 2
                t.put(x, y, mat, (2 if lit else 0) if corner else 3 if lit and dent else 2 if lit else 1)
            elif near[0] == 1:
                corner = sum(d[s] == 1 for s in sides) > 1
                far = run - (x0 if near[2] in 'ns' else y0) > ((x1 - x0) if near[2] in 'ns' else (y1 - y0)) * 2 // 3
                t.put(x, y, mat, 5 if corner else (7 if far else 8) + min(0, wear(run)) if lit else 5 + min(0, wear(run, 2)))


def lanes(span):
    """Splits a span into boards of two or three pixels with a one pixel joint. Yields (board, place) per pixel."""
    count = max(1, round((span + 1) / 4))
    width, extra = divmod(span - (count - 1), count)
    order = sorted(range(count), key=lambda n: abs(n - (count - 1) / 2), reverse=True)      # outer boards get the spare pixels
    out = []
    for n in range(count):
        size = width + (n in order[:extra])
        out += [(n, k - size) for k in range(size)] + [(n, 0)]
    return out[:-1]


def boards(t, mat, x0, y0, x1, y1, across=False, rim='nesw'):
    """Boards set into a frame: a shadow along the frame, light in the middle and one lit edge per board."""
    if mat == 'iron':
        return sheet_iron(t, x0, y0, x1, y1, rim)
    top = len(t.ramps[mat]) - 1
    low, mid = (1, 4) if top > 5 else (1, 3)
    a0, b0 = (('n' in rim), ('w' in rim)) if across else (('w' in rim), ('n' in rim))
    a1, b1 = (('s' in rim), ('e' in rim)) if across else (('e' in rim), ('s' in rim))
    span, run = ((y1 - y0), (x1 - x0)) if across else ((x1 - x0), (y1 - y0))
    if span < 7:
        a0 = a1 = False                               # too low for a shadow and two boards
    if run < 5:
        b1 = False
    cells = lanes(span - a0 - a1)
    for y in range(y0, y1):
        for x in range(x0, x1):
            a, b = (y - y0, x - x0) if across else (x - x0, y - y0)
            near = [n for n, on in ((a, a0), (b, b0), (span - 1 - a, a1), (run - 1 - b, b1)) if on]
            if near and min(near) == 0:
                t.put(x, y, mat, low if wear(a + b, 3) > 0 else 0)
                continue
            board, k = cells[a - a0]
            if k == 0:
                t.put(x, y, mat, low if GRAIN[(b + 5 * board) % len(GRAIN)] > 0 else 0)
                continue
            size = -min(q for n, q in cells if n == board)
            place = k + size                          # 0 is the lit edge
            step = mid + (1 if place == 0 else -1 if place == size - 1 and size > 1 else 0)
            step += GRAIN[(b + 6 * board + 4 * place) % len(GRAIN)]
            shade = sum(1 for n in near if n == 1) if min(span, run) > 5 else 0
            t.put(x, y, mat, max(low + 1, min(top, step - shade)))


BANDS = (1, 0, 0, 1, 1, 0, -1, 0)
GLOW = ((4, 2), (3, 0), (5, 3), (4, 1), (2, -1), (4, 3), (3, 1), (5, 2), (3, -1))      # half widths of the light, row by row


def sheet_iron(t, x0, y0, x1, y1, rim='nesw'):
    """Cast plate: a shadow along the frame, a lit edge inside it, then ragged bands of light."""
    for y in range(y0, y1):
        wide, bright = GLOW[(y - y0) % len(GLOW)]
        for x in range(x0, x1):
            d = {'n': y - y0, 'w': x - x0, 's': y1 - 1 - y, 'e': x1 - 1 - x}
            near, off = min([d[s] for s in rim] or [9]), abs(x - (x0 + x1 - 1) / 2)
            side = min(d['w'], d['e'])
            if near == 0:
                step = 1 if d['n'] == 0 or d['w'] == 0 else 2
            elif near == 1 and rim:
                step = 6 if d['n'] == 1 and side > 1 else 5 if d['w'] == 1 else 3
            else:
                step = 4 + (off <= wide) + (off <= bright)
            t.put(x, y, 'iron', step)


def p_frame(t, m):
    """Trim. Up to three pixels wide it gets one tone per edge, larger faces get the bevel."""
    mat = m['frame']
    strip(t, mat) if min(t.w, t.h) <= 3 else plate(t, mat)


def strip(t, mat):
    """Narrow bar: lit edge, body and dark edge, worn along its length."""
    flat = t.h <= t.w
    n, length = (t.h, t.w) if flat else (t.w, t.h)
    top = len(t.ramps[mat]) - 1
    for y in range(t.h):
        for x in range(t.w):
            a, b = (y, x) if flat else (x, y)
            if n == 1:
                step = top - 2 + min(0, wear(b, 1))
            else:
                step = top - (wear(b) <= 0) if a == 0 else 2 + (wear(b, 2) > 0) if a == n - 1 else top - 3 + (wear(b, 1) > 0)
            if length > 3 and b in (0, length - 1):
                step -= 2 if a == 0 else 1
            t.put(x, y, mat, step)


def plate(t, mat):
    """Cast face: dark arris, lit lip and a body that darkens to the lower right."""
    top = len(t.ramps[mat]) - 1
    for y in range(t.h):
        for x in range(t.w):
            n, w, s, e = y, x, t.h - 1 - y, t.w - 1 - x
            if min(n, w) == 0:
                step = top - (wear(x + y) <= 0)
            elif min(s, e) == 0:
                step = 1
            else:
                step = top - 3 - (min(s, e) == 1) + (n == 1 and wear(x) > 0)
            t.put(x, y, mat, step)


def p_shade(t, m):
    """Trim facing down or inwards."""
    t.fill(m['frame'], lambda x, y: 2 if wear(x, y) > 0 else 1)


def p_panel(t, m):
    """Casing panel of the base. The foot below it closes the frame, so its lower rail is one pixel."""
    bevel(t, m['frame'], 0, 0, t.w, t.h, 'new')
    boards(t, m['panel'], 2, 2, t.w - 2, t.h - 1)
    low_rail(t, m)


def low_rail(t, m):
    for x in range(t.w):
        t.put(x, t.h - 1, m['frame'], 0 if x in (0, t.w - 1) else 1 if x % 5 else 2)


def bearing(t, mat, cx, cy):
    """Square boss with the shadow it throws. The shaft fills the four pixel hole, which is cut out."""
    for y in range(cy - 3, cy + 3):
        for x in range(cx - 3, cx + 3):
            u, v = x - cx + 3, y - cy + 3
            if min(u, v, 5 - u, 5 - v) == 0:
                corner = (u in (0, 5)) + (v in (0, 5)) > 1
                t.put(x, y, mat, 5 if corner else 8 + min(0, wear(x + y)) if v == 0 or u == 0 else 3 + max(0, wear(x + y)))
            elif 0 <= x < t.w and 0 <= y < t.h:
                t.px[y, x] = 0


def rail(t, mat, y, x0, x1):
    """Cross rail of a cabinet wall: lit on top, dark below."""
    for x in range(x0, x1):
        end = x in (x0, x1 - 1)
        t.put(x, y, mat, 5 if end else 7 + wear(x, 1))
        t.put(x, y + 1, mat, 3 + (wear(x, 2) > 0))


def tall(t, m):
    """Cabinet wall of the base: the casing panel up to the sill, a rail, then boards laid across."""
    f, sill = m['frame'], t.h - 11
    bevel(t, f, 0, 0, t.w, t.h, 'new')
    boards(t, m['panel'], 2, 2, t.w - 2, sill, across=True)
    boards(t, m['panel'], 2, sill + 2, t.w - 2, t.h - 1)
    rail(t, f, sill, 1, t.w - 1)
    low_rail(t, m)


def p_tall(t, m):
    tall(t, m)


def p_tall_side(t, m):
    tall(t, m)
    bearing(t, m['frame'], t.w // 2, t.h - 6)


def p_head_wall(t, m):
    """Cabinet wall of the head, framed all around."""
    bevel(t, m['frame'], 0, 0, t.w, t.h)
    boards(t, m['panel'], 2, 2, t.w - 2, t.h - 2)


def p_head_side(t, m):
    """Head wall whose lower edge holds the top of the bearing, 16 px below its upper edge."""
    p_head_wall(t, m)
    bearing(t, m['frame'], t.w // 2, 16)


def p_head_side_in(t, m):
    p_inner(t, m)
    t.px[14:, t.w // 2 - 2:t.w // 2 + 2] = 0


def p_boss_low(t, m):
    """Rest of that bearing, below the wall."""
    plate(t, m['frame'])
    bearing(t, m['frame'], t.w // 2, 1)


def p_boss_low_in(t, m):
    t.fill('metal', lambda x, y: 1)
    t.px[:3, 2:6] = 0


def p_side_in(t, m):
    p_inner(t, m)
    t.px[t.h - 8:t.h - 4, t.w // 2 - 2:t.w // 2 + 2] = 0


def p_inner(t, m):
    """Dark lining, a little lighter along its edges."""
    t.fill('iron', lambda x, y: 2 if y == 0 else 1 if y < 3 or y == t.h - 1 else 0)


def p_pit(t, m):
    t.fill('metal', lambda x, y: 0 if 1 < x < t.w - 2 and 1 < y < t.h - 2 else 1 if wear(x, y) < 0 else 2)


def p_under(t, m):
    t.fill('iron', lambda x, y: 1 if min(x, y, t.w - 1 - x, t.h - 1 - y) == 0 else 3 + BANDS[y % len(BANDS)])


def p_board(t, m):
    """Backboard, read behind the trays, in the shadow of the rails."""
    if m['skin'] == 'iron':                       # no casing: bare boards between the rails
        return boards(t, 'wood', 0, 0, t.w, t.h, rim='ews')
    f = m['skin_frame']
    boards(t, m['skin'], 2, 2, t.w - 2, t.h - 2, across=True)
    for y in range(t.h):
        for x, step in ((0, 2), (1, 7 + min(0, wear(y))), (t.w - 2, 5 + min(0, wear(y, 2))), (t.w - 1, 1)):
            t.put(x, y, f, step)
    rail(t, f, 0, 1, t.w - 1)
    rail(t, f, t.h - 2, 1, t.w - 1)


def p_rail(t, m):
    """Channel the trays run in, in industrial iron. A casing covers its outer plate."""
    f = m['skin_frame']
    if t.w > 3 and m['skin'] != 'iron':
        boards(t, m['skin'], 1, 1, t.w - 1, t.h - 1)
        for y in range(t.h):
            t.put(0, y, f, 7 + wear(y))
            t.put(t.w - 1, y, f, 1 + (wear(y, 2) > 0))
        for x in range(1, t.w - 1):
            t.put(x, 0, f, 7 + min(0, wear(x)))
            t.put(x, t.h - 1, f, 2)
        return
    if t.w > 3:
        # A rolled section: bright lip, a hollow that rounds into shadow, and a seam at every block.
        curve = (7, 6, *[5, 4, 4, 3, 3, 3][:t.w - 4], 2, 1)
        for y in range(t.h):
            for x in range(t.w):
                step = curve[x] + (BANDS[y % len(BANDS)] if 0 < x < t.w - 2 else 0)
                if y == 0:
                    step = curve[x] + 1
                elif y == t.h - 1:
                    step = 1
                elif y == t.h - 2:
                    step -= 1
                t.put(x, y, 'iron', step)
    elif t.w == 1:
        t.fill('iron', lambda x, y: 6 + min(0, wear(y)))
    else:
        t.fill('iron', lambda x, y: 7 + min(0, wear(y)) if x == 0 else 3 + BANDS[y % len(BANDS)])


def p_bed(t, m):
    """Inside of the channel."""
    t.fill('iron', lambda x, y: 1 if x in (0, t.w - 1) else 2 + (wear(y, x) > 0))


def p_roof(t, m):
    bevel(t, m['frame'], 0, 0, t.w, t.h)
    boards(t, m['panel'], 2, 2, t.w - 2, t.h - 2)


def p_lintel(t, m):
    """Front of the mouth: trim over the root of the curtain."""
    f = m['frame']
    for x in range(t.w):
        end = x in (0, t.w - 1)
        t.put(x, 0, f, 4 if end else 8 + min(0, wear(x)))
        for y in range(1, t.h):
            t.put(x, y, f, 1 if end or y == t.h - 1 and wear(x, 2) <= 0 else 2)


def p_flap(t, m):
    """Rubber flap: rounded across, dark under the lintel, with a lit fold near its tip."""
    def tone(x, y):
        step = (5, 3, 1)[min(x, 2)] + (wear(y, x) if x < 2 else 0)
        return step - (2 if y == 0 else 1 if y in (1, t.h - 1) else -1 if y == t.h - 3 else 0)
    t.fill('metal', tone)


def p_plate_iron(t, m):
    """Iron shelf below the mat. Only its one pixel rim shows from above."""
    t.fill('iron', lambda x, y: (7 if min(x, y) == 0 else 5) + (wear(x + y) if min(x, y, t.w - 1 - x, t.h - 1 - y) == 0 else -1))


def p_plate_under(t, m):
    """Folded iron sheet: lit rim, bands of light and one stiffening rib."""
    sheet_iron(t, 0, 0, t.w, t.h, '')
    for x in range(t.w):
        t.put(x, 0, 'iron', 7 + min(0, wear(x)))
        t.put(x, t.h - 1, 'iron', 2)
    for y in range(1, t.h - 1):
        t.put(0, y, 'iron', 6 + min(0, wear(y)))
        t.put(t.w - 1, y, 'iron', 2)
    for x in range(2, t.w - 2):
        t.put(x, t.h // 2 - 1, 'iron', 7)
        t.put(x, t.h // 2, 'iron', 1)


def p_plate_edge(t, m):
    t.fill('iron', lambda x, y: 7 + min(0, wear(x)))


MAT = ('573375', '642335', '532325', '542335', '632325', '563364')


def p_mat(t, m):
    """Rubber mat painted like a Belt: worn brown sides, dark middle and the light marks of a seam."""
    for y, row in enumerate(MAT):
        for x, step in enumerate(row):
            t.put(x, y, 'rubber', int(step))


def p_mat_edge(t, m):
    t.fill('rubber', lambda x, y: 3 + min(0, wear(x)))


def p_pin(t, m):
    t.fill('iron', lambda x, y: 7 if y == 0 else 4)


def p_mini_wall(t, m):
    """Cabinet wall of the item, with a one pixel frame."""
    f = m['frame']
    boards(t, m['panel'], 1, 1, t.w - 1, t.h - 1, rim='n')
    t.fill(f, lambda x, y: (5 if x in (0, t.w - 1) else 7 + min(0, wear(x))) if y == 0 else 2, y1=1)
    t.fill(f, lambda x, y: 2, y0=t.h - 1)
    for y in range(1, t.h - 1):
        t.put(0, y, f, 7 + min(0, wear(y)))
        t.put(t.w - 1, y, f, 3)


def p_mini_board(t, m):
    boards(t, 'wood', 0, 0, t.w, t.h, rim='ew')


def p_mini_flaps(t, m):
    t.fill('metal', lambda x, y: 0 if x % 2 else 5 if y else 2)


def p_mini_mat(t, m):
    t.fill('iron', lambda x, y: 7)
    for y in range(1, t.h - 1):
        for x in range(1, t.w - 1):
            t.put(x, y, 'rubber', 5 if x in (1, t.w - 2) else 2)


STYLE = Style(RAMPS, CASINGS, {k[2:]: v for k, v in list(globals().items()) if k.startswith('p_')})


# ------------------------------------------------------------------------------------- geometry
def channel(y0, y1, drop='up down'):
    """The track of each side: a U channel. Pins climb along its front lip and return along the back one."""
    return [
        *pair('plate', (1, y0, 9), (2, y1, 15), 'rail', drop=drop, east='bed'),
        *pair('guide_front', (2, y0, 9), (3, y1, 10), 'rail', drop='west'),
        *pair('guide_back', (2, y0, 14), (3, y1, 15), 'rail', drop='west'),
    ]


def mouth():
    """Belt tunnel sized hood."""
    return [
        *pair('jamb', (0, 13, -2), (2, 23, 1), 'frame', down='shade', east='shade'),
        box('lintel', (0, 23, -2), (16, 25, 0), 'frame', north='lintel', down='shade'),
    ]


def cabinet_base():
    """Closed on every side up to 20 px, above the highest point of the lower turn (18.5 px)."""
    return [
        box('foot', (0, 0, 0), (16, 2, 16), 'frame', up='pit', down='under'),
        box('front', (0, 2, 0), (16, 13, 1), 'frame', drop='down', north='panel', south='inner'),
        *pair('side', (0, 2, 1), (1, 20, 15), None, west='tall_side', east='side_in', up='frame', north='frame'),
        box('rear', (0, 2, 15), (16, 20, 16), 'frame', drop='down', north='inner', south='tall'),
        *pair('lid', (1, 19, 1), (3, 20, 9), 'frame', drop='west', down='shade'),
        *mouth(),
    ]


def cabinet_head():
    """Closed from 9 px, below the start of the upper turn, to a roof clear of the folding tray."""
    return [
        box('sill', (0, 9, 0), (16, 13, 1), 'frame', down='shade', south='shade'),
        *pair('side', (0, 9, 1), (1, 24, 15), None, west='head_side', east='head_side_in', down='shade', north='frame'),
        box('rear', (0, 9, 15), (16, 24, 16), 'frame', drop='up', south='head_wall', north='inner', down='shade'),
        *pair('bearing', (0, 4, 4), (1, 9, 12), 'frame', drop='up', west='boss_low', east='boss_low_in', down='shade'),
        *mouth(),
        *pair('cheek', (0, 23, 0), (1, 24, 1), 'frame', drop='up down north'),
        box('roof', (0, 24, 0), (16, 25, 16), 'frame', drop='north', up='roof', down='shade'),
    ]


def rubber_tray():
    """
    Iron shelf with a rubber mat laid on it. The mat top is the cargo surface.
    The mat is sunk half a pixel in the plate, so that the tray clears the board on its way down.
    """
    return [
        box('plate', (4, 7, 2), (12, 8, 10), 'plate_edge', up='plate_iron', down='plate_under'),
        box('mat', (5, 7.5, 3), (11, 8.5, 9), 'mat_edge', drop='down', up='mat'),
        box('pin', (2, 7.5, 10), (14, 8.5, 11), 'pin'),
    ]


def board(y0, y1):
    return box('board', (2, y0, 11), (14, y1, 12), 'frame', drop='east west', north='board', south='board')


def track_end():
    """Channel of the head, closed one pixel above the turn of the pins."""
    return [*channel(0, 17), *pair('cap', (1, 17, 9), (3, 18, 15), 'frame')]


def item():
    """Miniature with the mouths on opposite sides, so the icon shows the column and a tray between them."""
    return [
        box('foot', (2, 0, 2), (14, 1, 14), 'frame', down='under'),
        box('base', (3, 1, 4), (13, 7, 13), 'mini_wall', drop='down', up='pit'),
        *pair('shaft', (2, 2, 7), (3, 4, 9), 'pin', drop='east'),
        box('low_sill', (3, 2, 2), (13, 3, 4), 'frame', drop='south', down='shade'),
        *pair('low_jamb', (3, 3, 2), (4, 7, 4), 'frame', drop='up down south', east='shade'),
        box('low_flaps', (4, 3, 3), (12, 7, 4), 'mini_flaps', drop='up down south east west'),
        box('low_lintel', (3, 7, 2), (13, 8, 4), 'frame', down='shade', south='shade'),
        *pair('track', (4, 7, 9), (5, 11, 12), 'rail', drop='up down'),
        box('board', (5, 7, 10), (11, 11, 11), 'mini_board', drop='up down east west'),
        box('tray', (5, 8, 4), (11, 9, 10), 'plate_edge', drop='south', up='mini_mat', down='plate_under'),
        box('head', (3, 11, 3), (13, 15, 13), 'mini_wall', drop='up', down='shade'),
        box('high_sill', (3, 10, 13), (13, 11, 15), 'frame', down='shade'),
        *pair('high_jamb', (3, 11, 13), (4, 15, 15), 'frame', drop='up down north', east='shade'),
        box('high_flaps', (4, 11, 13), (12, 15, 14), 'mini_flaps', drop='up down north east west'),
        box('high_lintel', (3, 15, 13), (13, 16, 15), 'frame', drop='north', down='shade'),
        box('roof', (3, 15, 3), (13, 16, 13), 'frame', drop='down south', up='roof'),
    ]


COLUMN = {
    'open/bottom': [*cabinet_base(), *channel(13, 16, 'up')],
    'open/middle': [*channel(0, 16), board(3, 16)],
    'open/top_track': [*track_end(), board(3, 13), *pair('floor', (1, 9, 1), (3, 10, 9), 'frame', drop='west', up='shade')],
    'open/top_port': cabinet_head(),
}
SHELF = rubber_tray()
# First of four. They reach the belt, so that no slit shows a tray turning behind them.
FLAP = [box('flap', (2, 13, -1), (5, 23, 0), 'flap')]
ITEM = item()
