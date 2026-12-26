"""Review scenes for the Model Preview Studio.

Scenes place the exported Java models next to real Create models read from the Gradle cache, so
docking and clearances are checked against the same geometry the game uses. They land in build/,
which Git ignores, because they embed Create textures. Only the manifest is kept.
"""
from __future__ import annotations

import base64
import json
import math
import zipfile
from pathlib import Path

import circuit

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'common/src/main/resources/assets'
OUT = ROOT / 'build/model-preview'
MANIFEST = ROOT / 'docs/model-preview/manifest.json'
LIFT = 'create_conveyor_lift:block/conveyor_lift/'
YAW = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
STEP = {'north': (0, 0, -1), 'east': (1, 0, 0), 'south': (0, 0, 1), 'west': (-1, 0, 0)}
EMPTY_PNG = base64.b64decode('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==')


def create_jar():
    cache = Path.home() / '.gradle/caches/modules-2/files-2.1/com.simibubi.create/create-1.21.1'
    jars = sorted(cache.glob('6.0.10-280/*/*-slim.jar')) or sorted(cache.glob('6.0.10-280/*/*.jar'))
    if not jars:
        raise SystemExit('Create 6.0.10-280 is not in the Gradle cache. Run a NeoForge build first.')
    return zipfile.ZipFile(jars[0])


class Library:
    def __init__(self):
        # The jar holds no vanilla models. A full cube is the only one the cargo needs.
        cube = {'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {
            side: {'uv': [0, 0, 16, 16], 'texture': '#all'} for side in ('north', 'east', 'south', 'west', 'up', 'down')}}]}
        self.jar, self.models = create_jar(), {'minecraft:block/cube_all': cube, 'block/cube_all': cube}

    def read(self, rid, kind, ext):
        ns, path = rid.split(':') if ':' in rid else ('minecraft', rid)
        rel = f'{ns}/{kind}/{path}{ext}'
        local = ASSETS / rel
        if local.is_file():
            return local.read_bytes()
        try:
            return self.jar.read('assets/' + rel)
        except KeyError:
            return None

    def model(self, rid):
        if rid not in self.models:
            raw = self.read(rid, 'models', '.json')
            data = json.loads(raw) if raw else {}
            if data.get('parent'):
                base = self.model(data['parent'])
                data = {**base, **data, 'textures': {**base.get('textures', {}), **data.get('textures', {})}}
            self.models[rid] = data
        return self.models[rid]


class Scene:
    """Blockbench-style scene. UVs stay in the 0..16 space of the source models."""

    def __init__(self, lib):
        self.lib, self.elements, self.outliner, self.textures = lib, [], [], {}

    def texture(self, rid):
        if rid not in self.textures:
            png = self.lib.read(rid, 'textures', '.png') or EMPTY_PNG
            self.textures[rid] = (len(self.textures), png)
        return self.textures[rid][0]

    def add(self, rid, at=(0, 0, 0), facing='north', scale=1, shift=(0, 0, 0), pitch=0, hinge=None, hide=(), yaw=None,
            only=None):
        """at: block position. shift: pixels, applied before the facing. pitch: degrees about the hinge."""
        model = self.lib.model(rid)
        if not model.get('elements'):
            raise ValueError(f'no geometry in {rid}')
        base = [16 * v for v in at]
        ids = []

        def place(p):
            return [base[i] + shift[i] + 8 + (p[i] - 8) * scale if i != 1 else base[i] + shift[i] + p[i] * scale
                    for i in range(3)]

        for e in model['elements']:
            name = e.get('name') or ''
            if any(name.startswith(h) for h in hide) or (only and not name.startswith(only)):
                continue
            uid = f'e{len(self.elements)}'
            rot = e.get('rotation') or {}
            rotation = [0, 0, 0]
            if rot.get('angle'):
                rotation['xyz'.index(rot['axis'])] = rot['angle']
            faces = {}
            for side, f in e['faces'].items():
                ref = f['texture']
                while ref.startswith('#'):
                    ref = model['textures'][ref[1:]]
                faces[side] = {'uv': f['uv'], 'texture': self.texture(ref), 'rotation': f.get('rotation', 0)}
            self.elements.append({
                'name': name, 'uuid': uid, 'from': place(e['from']), 'to': place(e['to']),
                'origin': place(rot.get('origin', (8, 8, 8))), 'rotation': rotation, 'faces': faces})
            ids.append(uid)
        node = {'name': rid, 'origin': [0, 0, 0], 'rotation': [0, 0, 0], 'children': ids}
        if pitch:
            node = {'name': 'hinge', 'origin': place(hinge), 'rotation': [pitch, 0, 0], 'children': [node]}
        turn = YAW[facing] if yaw is None else yaw
        centre = [base[0] + 8, base[1] + 8, base[2] + 8]
        self.outliner.append({'name': rid, 'origin': centre, 'rotation': [0, -turn, 0], 'children': [node]})
        return self

    # ---- lift parts
    def tray(self, d, height, at=(0, 0, 0), facing='north', cargo=None, port=None):
        """One tray at distance d (pixels) along the circuit, with cargo sliding out to `port` at the ends."""
        y, z, angle = circuit.pose(d, height)
        self.add(LIFT + 'shelf', at, facing, shift=(0, y - 8, z - 10.5), pitch=angle, hinge=(8, 8, 10.5))
        if cargo:
            self.cargo(cargo, y + circuit.SURFACE, at, facing, circuit.CARGO_Z - 8, circuit.slide(d, height), port or facing)
        return self

    def trays(self, height, phase=0, at=(0, 0, 0), facing='north', cargo=(), port=None):
        """The whole circuit, phase trays along. cargo lists what the trays of the carrying run hold, from the bottom up."""
        cargo = list(cargo)
        for i in range(2 * height):
            d = circuit.path(phase + i, height)
            self.tray(d, height, at, facing, cargo.pop(0) if cargo and d <= 16 * (height - 1) else None, port)
        return self

    def cargo(self, kind, surface, at=(0, 0, 0), facing='north', dz=0, slide=0, port='north'):
        """Rests on `surface`. slide moves it from its place in the block to the edge of the mouth."""
        rid, scale = {'package': ('create:item/package/cardboard_12x12', .75),
                      'low_package': ('create:item/package/cardboard_12x10', .75),
                      'casing': ('create:block/andesite_casing', .25)}[kind]
        front, out = STEP[facing], STEP[port]
        shift = [(-front[i] * dz) * (1 - slide) + out[i] * 8 * slide for i in (0, 2)]
        return self.add(rid, at, scale=scale, shift=(shift[0], surface, shift[1]), yaw=0)

    def curtain(self, at, facing, angles=(0, 0, 0, 0)):
        for i, angle in enumerate(angles):
            self.add(LIFT + 'flap', at, facing, shift=(3 * i, 0, 0), pitch=angle, hinge=(8, circuit.FLAP_Y, circuit.FLAP_Z))
        return self

    def shafts(self, at, facing, length=1, side=None):
        """Bearing stubs plus the neighbouring Create shaft on one side, west unless told otherwise."""
        side = side or {'north': 'west', 'east': 'north', 'south': 'east', 'west': 'south'}[facing]
        turn = {'south': 0, 'west': 90, 'north': 180, 'east': 270}
        for s in (side, {'west': 'east', 'east': 'west', 'north': 'south', 'south': 'north'}[side]):
            self.add(LIFT + 'shaft_stub', at, yaw=turn[s])
        d = STEP[side]
        for i in range(length):
            pos = tuple(at[k] + d[k] * (i + 1) for k in range(3))
            self.add('create:block/shaft_half', pos, yaw=turn[side])
            self.add('create:block/shaft_half', pos, yaw=turn[side] + 180)
        return self

    def belt(self, at, facing, length=2, cargo=None):
        """Belt that ends against the mouth of the lift at `at`, which faces `facing`."""
        d = STEP[facing]
        for i in range(1, length + 1):
            pos = tuple(at[k] + d[k] * i for k in range(3))
            part = 'end' if i == 1 else 'start' if i == length else 'middle'
            self.add(f'create:block/belt/{part}', pos, facing)
        if cargo:
            pos = tuple(at[k] + d[k] * 2 for k in range(3))
            self.cargo(cargo, 13, pos, facing)
        return self

    def lift(self, height, bottom='north', top='north', casing='default', style='open', windows=None, at=(0, 0, 0),
             hide=(), shafts=('bottom', 'top'), curtains=((0,) * 4, (0,) * 4)):
        """style: open or closed. windows: one flag per middle of a closed lift."""
        tail = '' if casing == 'default' else '_' + casing
        x, y, z = at
        root = f'{LIFT}{style}/'
        self.add(root + 'bottom' + tail, at, bottom, hide=hide)
        for i in range(1, height - 1):
            panes = (windows or [True] * height) if style == 'closed' else [False] * height
            glass = '_window' if panes[i - 1] else ''
            end = '_hood' if i == 1 else '_joint' if panes[i - 1] != panes[i - 2] else ''
            self.add(f'{root}middle{glass}{end}{tail}', (x, y + i, z), bottom, hide=hide)
        head = (x, y + height - 1, z)
        hood = '_hood' if height == 2 else ''
        self.add(f'{LIFT}open/top_track{hood}{tail}', head, bottom, hide=hide)
        if style == 'open':
            self.add(root + 'top_port' + tail, head, top, hide=hide)
        else:
            self.add(root + 'top' + hood + tail, head, top, hide=hide)
            if hood:
                walls = 'walls' if (YAW[top] - YAW[bottom]) % 180 == 0 else 'flanks'
                self.add(f'{root}top_hood_{walls}{tail}', head, bottom, hide=hide)
        self.curtain(at, bottom, curtains[0]).curtain(head, top, curtains[1])
        if 'bottom' in shafts:
            self.shafts(at, bottom)
        elif shafts:
            self.stubs(at, bottom)
        if 'top' in shafts:
            self.shafts(head, top, 0)
        return self

    def stubs(self, at, facing):
        return self.shafts(at, facing, 0)

    def fit(self):
        """Scale and centre the scene on the fixed 466 px frame of the horns-browser profile."""
        def turn(p, node):
            q = [p[i] - node['origin'][i] for i in range(3)]
            for axis, angle in enumerate(node['rotation']):
                c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
                i, j = ((1, 2), (2, 0), (0, 1))[axis]
                q[i], q[j] = q[i] * c - q[j] * s, q[i] * s + q[j] * c
            return [q[i] + node['origin'][i] for i in range(3)]

        boxes, points = {e['uuid']: e for e in self.elements}, []

        def walk(node, chain):
            for child in node['children']:
                if isinstance(child, dict):
                    walk(child, [child, *chain])
                    continue
                e = boxes[child]
                for k in range(8):
                    p = [e['to' if k >> i & 1 else 'from'][i] for i in range(3)]
                    for n in (e, *chain):
                        p = turn(p, n)
                    points.append(p)

        walk({'children': self.outliner}, [])
        lo, hi = ([f(p[i] for p in points) for i in range(3)] for f in (min, max))
        mid = [(a + b) / 2 for a, b in zip(lo, hi)]
        a, b = math.radians(29), math.radians(21)
        flat = [((p[0] - mid[0]) * math.cos(a) + (p[2] - mid[2]) * math.sin(a),
                 ((p[0] - mid[0]) * math.sin(a) - (p[2] - mid[2]) * math.cos(a)) * math.sin(b)
                 - (p[1] - mid[1]) * math.cos(b)) for p in points]
        k = 11 / max(max(abs(v) for v in q) for q in flat)

        def shrink(p):
            return [8 + (p[i] - mid[i]) * k for i in range(3)]

        def rescale(node):
            node['origin'] = shrink(node['origin'])
            for child in node['children']:
                if isinstance(child, dict):
                    rescale(child)
        for e in self.elements:
            e['from'], e['to'], e['origin'] = shrink(e['from']), shrink(e['to']), shrink(e['origin'])
        for node in self.outliner:
            rescale(node)

    def save(self, name):
        OUT.mkdir(parents=True, exist_ok=True)
        self.fit()
        path = OUT / f'{name}.bbmodel'
        path.write_text(json.dumps({
            'meta': {'format_version': '4.10', 'model_format': 'free'}, 'name': name,
            'resolution': {'width': 16, 'height': 16}, 'elements': self.elements, 'outliner': self.outliner,
            'textures': [{'name': rid, 'id': str(i), 'source': 'data:image/png;base64,' + base64.b64encode(png).decode()}
                         for rid, (i, png) in self.textures.items()],
        }), encoding='utf-8')
        return path


FLAP_IN = (-14, -8, -15, -11)     # the wave of FlapStuffs.flapAngle, frozen halfway
FLAP_OUT = (28, 16, 30, 22)


def build_scenes():
    lib = Library()
    topics = []

    def topic(name, text):
        topics.append({'name': name, 'text': text, 'previews': []})

    def show(name, text, scene=None, file=None, model=None):
        entry = {'name': name, 'text': text, 'profile': 'horns-browser'}
        if scene is None:
            scene, file = Scene(lib).add('create_conveyor_lift:' + model), model.replace('/', '_')
        entry['model'] = '../../build/model-preview/' + scene.save(file).name
        topics[-1]['previews'].append(entry)

    def column(style, casing='default', windows=None, facing='north', height=4, phase=.3):
        """A running lift with belts, seen from the front, or from behind when it faces south."""
        out = {'north': 'south', 'south': 'north'}[facing]
        s = Scene(lib).lift(height, facing, out, casing, style, windows)
        s.belt((0, 0, 0), facing, 2, 'package').belt((0, height - 1, 0), out, 2, 'low_package')
        return s.trays(height, phase, facing=facing, cargo=('package', None, 'casing'), port=out)

    topic('01   The three states', 'The open lift is the standard item. The enclosed one is a separate item, and the Wrench switches each segment between glass and wall.')
    show('Open', 'A boarded column between two closed cabinets.', column('open'), 'open_front')
    show('Enclosed, glass', 'The open lift with a shell around its column.', column('closed'), 'glass_front')
    show('Enclosed, walls', 'The same shell with walls in place of the glass.', column('closed', windows=[False, False]), 'closed_front')
    show('Open, from behind', 'Trays come back folded, parallel to the track.', column('open', facing='south'), 'open_back')
    show('Enclosed, glass, from behind', 'The slot in the cover shows the trays coming back.', column('closed', facing='south'), 'glass_back')
    show('Enclosed, walls, from behind', 'The slot stays when the glass goes.', column('closed', windows=[False, False], facing='south'), 'closed_back')

    topic('02   Tray circuit', 'No tray appears or vanishes: all of them go around. Up and down use the same path in opposite directions.')
    for k in range(4):
        show(f'Frame {k + 1} of 4', 'One full step of the circuit.' if k == 0 else '',
             Scene(lib).lift(3, 'north', 'south').trays(3, k / 4), f'loop_{k}')
    travel, loop = 16, circuit.loop_length(2)
    s = Scene(lib).add(LIFT + 'open/top_track', (0, 1, 0), 'south')
    for k in range(4):
        s.tray(travel + k * circuit.TOP_FOLD / 3, 2, facing='south')
    show('Upper turn', 'The same tray at four moments: it folds while it rolls to the back. The head cabinet hides this in the game.', s, 'turn_top')
    s = Scene(lib).add(LIFT + 'open/middle', facing='south')
    for k in range(4):
        s.tray(loop - k * circuit.BOTTOM_FOLD / 3, 2, facing='south')
    show('Lower turn', 'Without the base in front. It opens late, to clear the cargo of the tray ahead.', s, 'turn_bottom')

    topic('03   Curtain and cargo', 'The curtain moves and sounds like the Funnels of Create, and rests on cargo that stands in the mouth.')

    def mouth(curtain, cargo=None, at_belt=None):
        s = Scene(lib).lift(2, 'north', 'south', shafts=('bottom',), curtains=(curtain, (0,) * 4)).belt((0, 0, 0), 'north', 2, at_belt)
        return s.cargo(cargo, 13, slide=1) if cargo else s
    show('At rest', 'Four flaps, like on Funnels.', mouth((0,) * 4), 'curtain_rest')
    show('Going in', 'Pushed inward.', mouth(FLAP_IN, at_belt='casing'), 'curtain_in')
    show('Coming out', 'Pushed outward.', mouth(FLAP_OUT, at_belt='casing'), 'curtain_out')
    show('Package in the mouth', 'The curtain rests on it until a tray passes.', mouth((-83,) * 4, 'package'), 'curtain_hold')
    s = Scene(lib).add(LIFT + 'open/middle').tray(-4.5, 3).cargo('package', 8.5, dz=circuit.CARGO_Z - 8)
    show('Package on a tray', 'The box stands on the rubber mat.', s, 'tray_package')
    s = Scene(lib).add(LIFT + 'open/middle').tray(-4.5, 3).cargo('casing', 8.5, dz=circuit.CARGO_Z - 8)
    show('Block on a tray', 'Same height as items on Belts and Depots.', s, 'tray_block')

    topic('04   Casings', 'The geometry stays: a casing only swaps the texture, on both items.')
    for casing, label in (('andesite', 'Andesite'), ('brass', 'Brass'), ('copper', 'Copper'), ('industrial_iron', 'Industrial Iron'),
                          ('weathered_iron', 'Weathered Iron'), ('railway', 'Train Casing')):
        show(f'Open · {label}', '', column('open', casing), f'open_{casing}')
        show(f'Enclosed · {label}', 'Glass below, wall above.', column('closed', casing, [True, False]), f'closed_{casing}')
        show(f'Enclosed, from behind · {label}', '', column('closed', casing, [True, False], 'south'), f'closed_{casing}_back')

    topic('05   Brackets', 'Clamps on the segments between the ports. They hold the tracks from the sides, clear of the trays and their cargo.')
    for style, title in (('open', 'Open'), ('closed', 'Enclosed')):
        for material in ('wooden', 'metal'):
            for facing, view in (('north', ''), ('south', ', from behind')):
                s = column(style, facing=facing)
                for i in (1, 2):
                    s.add(f'{LIFT}bracket/{style}_{material}', (0, i, 0), facing)
                show(f'{title} · {material}{view}', '', s, f'bracket_{style}_{material}_{facing}')

    topic('06   Docking', 'The tracks follow the base. The top mouth turns on its own.')
    for top, label in (('north', 'Top at 0°'), ('east', 'Top at 90°'), ('south', 'Top at 180°')):
        for style, title in (('open', 'open'), ('closed', 'enclosed')):
            s = Scene(lib).lift(3, 'north', top, style=style).belt((0, 0, 0), 'north', 2, 'package').belt((0, 2, 0), top, 2, 'package')
            show(f'{label}, {title}', '', s.trays(3, .25), f'dock_{style}_{top}')
    for style, title in (('open', 'open'), ('closed', 'enclosed')):
        s = Scene(lib).lift(2, 'north', 'south', style=style).belt((0, 0, 0), 'north', 2).belt((0, 1, 0), 'south', 2)
        show(f'Two blocks, {title}', 'Minimum height.', s.trays(2, .25), f'dock_min_{style}')

    topic('07   Items and parts', 'Inventory icons and the parts that move.')
    show('Conveyor Lift', 'The board and the tray between the cabinets.', model='item/conveyor_lift')
    show('Enclosed Conveyor Lift', 'The same lift behind glass.', model='item/enclosed_conveyor_lift')
    show('Tray', 'Industrial iron plate with a rubber mat.', model='block/conveyor_lift/shelf')

    MANIFEST.parent.mkdir(parents=True, exist_ok=True)
    MANIFEST.write_text(json.dumps({
        'title': 'Create: Conveyor Lift',
        'description': 'Visual review · Open and enclosed lift, trays, curtain and docking',
        'topics': [{**t, 'previews': [{k: v for k, v in p.items() if v} for p in t['previews']]} for t in topics],
    }, indent=2, ensure_ascii=False) + '\n', encoding='utf-8', newline='\n')
    print('scenes:', sum(len(t['previews']) for t in topics), 'previews in', len(topics), 'topics')


if __name__ == '__main__':
    build_scenes()
