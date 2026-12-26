"""Checks the exported Conveyor Lift models: format limits, coplanar faces and moving clearances.

    python -B blockbench/tools/check_models.py
"""
from __future__ import annotations

import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import circuit

ASSETS = Path(__file__).resolve().parents[2] / 'common/src/main/resources/assets/create_conveyor_lift'
BLOCK = ASSETS / 'models/block/conveyor_lift'
PLANE = {'north': (2, 0), 'south': (2, 1), 'west': (0, 0), 'east': (0, 1), 'down': (1, 0), 'up': (1, 1)}
TURN = {'north': 0, 'east': 1, 'south': 2, 'west': 3}
SIDES = ('north', 'east', 'south', 'west')
HINGE = (8, 10.5)        # y, z of the tray hinge as authored
PACKAGE = 9              # edge of the largest cargo
# Contact that belongs to the mechanism: pins run in the guides, the curtain gives way to cargo.
PIN_PLAY = .25
errors = []


def load(name):
    return json.loads((BLOCK / f'{name}.json').read_text(encoding='utf-8'))


def boxes(name, up=0, facing='north'):
    out = []
    for e in load(name)['elements']:
        a, b, sides = np.array(e['from'], float), np.array(e['to'], float), list(e['faces'])
        for _ in range(TURN[facing]):      # a quarter turn clockwise, as "y": 90 in a blockstate
            a, b = np.array((16 - b[2], a[1], a[0])), np.array((16 - a[2], b[1], b[0]))
            sides = [SIDES[(SIDES.index(s) + 1) % 4] if s in SIDES else s for s in sides]
        out.append((f"{name}:{e['name']}", a + (0, up, 0), b + (0, up, 0), sides))
    return out


def lift(style, height, top, bracket=False):
    """Every static box of a lift whose bottom faces north. An enclosed one has a window right above its bottom."""
    parts, up = boxes(style + '/bottom'), 16 * (height - 1)
    for i in range(1, height - 1):
        parts += boxes(style + '/middle' + ('' if i > 1 else '_hood' if style == 'open' else '_window_hood'), 16 * i)
        if bracket:
            parts += boxes(f'bracket/{style}_metal', 16 * i)
    parts += boxes('open/top_track' + ('_hood' if height == 2 else ''), up)
    if style == 'open':
        return parts + boxes('open/top_port', up, top)
    if height == 2:
        return parts + boxes('closed/top_hood', up, top) + boxes('closed/top_hood_' + ('walls' if TURN[top] % 2 == 0 else 'flanks'), up)
    return parts + boxes('closed/top', up, top)


def check_format():
    files = [*BLOCK.rglob('*.json'), *(ASSETS / 'models/item').glob('*.json')]
    for path in files:
        model = json.loads(path.read_text(encoding='utf-8'))
        for rid in model['textures'].values():
            ns, rel = rid.split(':')
            if ns == 'create_conveyor_lift' and not (ASSETS / 'textures' / f'{rel}.png').is_file():
                errors.append(f'{path.name}: missing texture {rid}')
        if not model.get('elements'):
            continue
        sheet, alpha = model['textures']['0'], None
        if sheet.startswith('create_conveyor_lift:'):
            alpha = np.array(Image.open(ASSETS / 'textures' / (sheet.split(':')[1] + '.png')))[:, :, 3]
        for e in model['elements']:
            if any(not -16 <= v <= 32 for v in e['from'] + e['to']):
                errors.append(f"{path.name}: {e['name']} is outside -16..32")
            if any(b <= a for a, b in zip(e['from'], e['to'])):
                errors.append(f"{path.name}: {e['name']} has no volume")
            for side, f in e['faces'].items():
                if any(not 0 <= v <= 16 for v in f['uv']):
                    errors.append(f"{path.name}: {e['name']}.{side} UV is outside 0..16")
                if alpha is not None:
                    k = alpha.shape[0] / 16
                    u0, v0, u1, v1 = (int(round(v * k + d)) for v, d in zip(f['uv'], (0, 0, .49, .49)))
                    if not alpha[v0:v1, u0:u1].any():
                        errors.append(f"{path.name}: {e['name']}.{side} is fully transparent")
    print('format:', len(files), 'models')


def check_grid():
    """Both lifts are drawn in whole pixels, except for the recess around a shaft."""
    for path in (*(BLOCK / 'open').glob('*.json'), *(BLOCK / 'closed').glob('*.json'), *(BLOCK / 'bracket').glob('*.json')):
        for e in json.loads(path.read_text(encoding='utf-8')).get('elements', ()):
            if any(v != int(v) for v in e['from'] + e['to']) and e['name'].split('_')[0] not in ('socket', 'reveal', 'hem'):
                errors.append(f"{path.name}: {e['name']} is off the pixel grid")


def check_blockstates():
    """Every state has a model, and every model named by a blockstate or an item exists."""
    count = 0
    for path in (ASSETS / 'blockstates').glob('*.json'):
        data = json.loads(path.read_text(encoding='utf-8'))
        for entry in (rule['apply'] for rule in data['multipart']) if 'multipart' in data else data['variants'].values():
            count += 1
            if not (ASSETS / 'models' / f"{entry['model'].split(':')[1]}.json").is_file():
                errors.append(f"{path.name}: missing model {entry['model']}")
    print('blockstates:', count, 'entries')


def check_coplanar(label, parts):
    faces = []
    for name, a, b, sides in parts:
        for side in sides:
            axis, end = PLANE[side]
            rest = [i for i in range(3) if i != axis]
            faces.append((side, round((b if end else a)[axis], 3), a[rest], b[rest], name))
    groups, found = {}, 0
    for f in faces:
        groups.setdefault(f[:2], []).append(f)
    for (side, plane), group in groups.items():
        axis, end = PLANE[side]
        rest = [k for k in range(3) if k != axis]
        for i, p in enumerate(group):
            for q in group[i + 1:]:
                lo, hi = np.maximum(p[2], q[2]), np.minimum(p[3], q[3])
                if not np.all(hi - lo > 1e-3):
                    continue
                # Coplanar faces only flicker if both can be seen: skip pairs buried in a third box.
                probe = np.zeros(3)
                probe[rest], probe[axis] = (hi + lo) / 2, plane + (.02 if end else -.02)
                if any(np.all(probe > a) and np.all(probe < b) for _, a, b, _ in parts):
                    continue
                found += 1
                errors.append(f'{label}: {p[4]} and {q[4]} share a {side} plane at {plane}')
    print(f'coplanar {label}: {found}')


def check_holes(label, parts):
    """Every side of a whole pixel model that open air can reach needs a face, or the player sees through it."""
    lo = np.floor(np.min([a for _, a, _, _ in parts], 0)).astype(int) - 1
    size = np.ceil(np.max([b for _, _, b, _ in parts], 0)).astype(int) + 1 - lo
    solid, painted = np.zeros(size, bool), {side: np.zeros(size, bool) for side in PLANE}
    for name, a, b, sides in parts:
        a, b = np.round(a - lo).astype(int), np.round(b - lo).astype(int)
        solid[tuple(slice(p, q) for p, q in zip(a, b))] = True
        if '_window' in name and ':cabin' in name:      # glass goes on upward, and nobody looks down on it from inside the head
            sides = [*sides, 'up']
        for side in sides:
            axis, end = PLANE[side]
            cut = [slice(p, q) for p, q in zip(a, b)]
            cut[axis] = b[axis] - 1 if end else a[axis]
            painted[side][tuple(cut)] = True
    air = np.zeros(size, bool)
    air[0, 0, 0] = True
    while True:                       # flood from a corner outside the model
        grown = air.copy()
        for axis in range(3):
            for step in (1, -1):
                moved = np.roll(air, step, axis)
                edge = [slice(None)] * 3
                edge[axis] = 0 if step == 1 else -1
                moved[tuple(edge)] = False
                grown |= moved
        grown &= ~solid
        if (grown == air).all():
            break
        air = grown
    found = 0
    for side, (axis, end) in PLANE.items():
        bare = solid & np.roll(air, -1 if end else 1, axis) & ~painted[side]
        if bare.any():
            found += int(bare.sum())
            at = np.argwhere(bare) + lo
            errors.append(f'{label}: {len(at)} px open to the {side}, from {at.min(0).tolist()} to {(at.max(0) + 1).tolist()}')
    print(f'holes {label}: {found}')


def cloud(a, b, step=.5):
    axes = [np.linspace(p, q, max(2, int((q - p) / step) + 1)) for p, q in zip(a, b)]
    return np.stack(np.meshgrid(*axes, indexing='ij'), -1).reshape(-1, 3)


def posed(points, pose):
    y, z, angle = pose
    c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    dy, dz = points[:, 1] - HINGE[0], points[:, 2] - HINGE[1]
    return np.stack([points[:, 0], y + dy * c - dz * s, z + dy * s + dz * c], 1)


def check_motion(style, height, top, bracket=False):
    """Runs one tray around the whole circuit past the lift, its shafts and the cargo it meets."""
    static = lift(style, height, top, bracket)
    for up, facing in ((0, 'north'), (16 * (height - 1), top)):
        for a, b in (((0, 6, 6), (1, 10, 10)), ((15, 6, 6), (16, 10, 10))):
            a, b = np.array(a, float), np.array(b, float)
            if TURN[facing] % 2:
                a, b = a[[2, 1, 0]], b[[2, 1, 0]]
            static.append(('shaft', a + (0, up, 0), b + (0, up, 0), []))
    lo, hi = np.array([s[1] for s in static]), np.array([s[2] for s in static])
    tray = [(n.split(':')[1], cloud(a, b)) for n, a, b, _ in boxes('shelf')]
    trays, travel = 2 * height, 16 * (height - 1)
    clearance, cargo_gap, hits = 1.0, 9.0, {}
    for position in np.arange(0, trays, 1 / 64):
        pose = circuit.pose(circuit.path(position, height), height)
        riders = []
        for k in range(1, trays):        # cargo on the other trays of the carrying run
            other = circuit.path(position + k, height)
            if other <= travel and circuit.slide(other, height) == 0:
                y = circuit.pose(other, height)[0] + circuit.SURFACE
                riders.append((np.array((8 - PACKAGE / 2, y, circuit.CARGO_Z - PACKAGE / 2)),
                               np.array((8 + PACKAGE / 2, y + PACKAGE, circuit.CARGO_Z + PACKAGE / 2))))
        near = np.nonzero((lo[:, 1] < pose[0] + 11) & (hi[:, 1] > pose[0] - 11))[0]
        for name, points in tray:
            p = posed(points, pose)
            low, high = p.min(0), p.max(0)
            for a, b in riders:
                if 'pin' not in name:
                    gap = np.maximum(a - p, p - b).max(1).min()
                    cargo_gap = min(cargo_gap, gap)
            for k in near:
                if np.any(lo[k] - high > 1) or np.any(low - hi[k] > 1):
                    continue
                gap = np.maximum(lo[k] - p, p - hi[k])
                depth = -gap.max(1).min()
                if depth > 1e-6:
                    key = (name[:-2] if name[-2] == '_' else name, static[k][0])
                    hits[key] = max(hits.get(key, 0), depth)
                if 'pin' not in name:
                    clearance = min(clearance, np.linalg.norm(np.maximum(gap, 0), axis=1).min())
    label = f'{style} {height} blocks, top {top}' + (', brackets' if bracket else '')
    print(f'motion {label}: tray clearance {clearance:.2f} px, cargo clearance {cargo_gap:.2f} px')
    if cargo_gap <= 0:
        errors.append(f'motion {label}: a tray cuts through cargo by {-cargo_gap:.2f} px')
    for (part, other), depth in sorted(hits.items()):
        if part == 'pin' and depth <= PIN_PLAY and ('guide' in other or 'leg' in other):
            continue      # the legs of a closed head are only touched out of sight
        errors.append(f'motion {label}: {part} enters {other} by {depth:.2f} px')


def check_cargo(style, height, top, bracket=False):
    """A 9 px package crosses both mouths at belt height and rides between them."""
    static, half, up = lift(style, height, top, bracket), PACKAGE / 2, 16 * (height - 1)
    ride = (np.array((8 - half, 13, 6.5 - half)), np.array((8 + half, 13 + up + PACKAGE, 6.5 + half)))
    sweeps = [('ride', *ride), ('bottom mouth', np.array((8 - half, 13, -half)), np.array((8 + half, 13 + PACKAGE, 6.5 + half)))]
    out = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}[top]
    for t in np.linspace(0, 1, 9):
        c = np.array((8 + 8 * t * out[0], 0, 6.5 * (1 - t) + t * (8 + 8 * out[1])))
        sweeps.append(('top mouth', c + (-half, 13 + up, -half), c + (half, 13 + up + PACKAGE, half)))
    worst = {}
    for label, a, b in sweeps:
        for name, p, q, _ in static:
            over = (np.minimum(b, q) - np.maximum(a, p)).min()
            if over > 1e-6:
                worst[(label, name)] = max(worst.get((label, name), 0), over)
    for (label, name), over in worst.items():
        # A sideways top mouth faces the end of one track. The curtain hides the 2 px they share.
        if label == 'top mouth' and top in ('east', 'west') and 'top_track' in name and over <= 2.5:
            continue
        # Two blocks with a sideways top: its bearing hangs 1 px into the back of the hood below.
        if label == 'bottom mouth' and height == 2 and top in ('east', 'west') and 'top' in name and over <= 1:
            continue
        errors.append(f'cargo {style} {height} top {top}: {name} blocks the {label} by {over:.2f} px')


if __name__ == '__main__':
    check_format()
    check_grid()
    check_blockstates()
    for name in ('shelf', 'flap', 'open/top_track', 'open/top_port'):
        check_coplanar(name, boxes(name))
    for style in ('open', 'closed'):
        for height in (2, 3, 4):
            for top in SIDES:
                if height == 4 and top != 'north':
                    continue
                check_coplanar(f'{style} {height} {top}', lift(style, height, top))
                check_holes(f'{style} {height} {top}', lift(style, height, top))
                check_cargo(style, height, top)
        for height, top in ((2, 'north'), (3, 'north'), (3, 'east'), (3, 'south')):
            check_motion(style, height, top)
        check_coplanar(f'{style} 4 brackets', lift(style, 4, 'north', True))
        check_holes(f'{style} 4 brackets', lift(style, 4, 'north', True))
        check_cargo(style, 4, 'north', True)
        check_motion(style, 3, 'north', True)
    print('\n'.join(errors) if errors else 'all checks passed')
    sys.exit(bool(errors))
