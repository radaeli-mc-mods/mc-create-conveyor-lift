"""Four design options for the open lift, exported outside the mod.

    python -B blockbench/tools/open_lift_study.py

Each option is a full set of open lift models under build/lift-study/<option>/, with the resource
names of docs/asset-contract.md, so scenes and checks can read it in place of the mod's assets.
Whole units everywhere. Only the tray sits half a unit up, because its hinge does.
"""
from __future__ import annotations

import json
import math
import sys
from pathlib import Path

import check_models as check
from lift_kit import Sheet, Style, box, pair, java_model, register
from open_lift import (COLUMN, FLAP, SHELF, STYLE, bearing, board, boards, channel, mouth, p_panel, plate, strip,
                       track_end)

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'build/lift-study'
SPACE = 'create_conveyor_lift'


# ------------------------------------------------------------------------------------- painters
def p_side(t, m):
    """Base side with the bearing at its shaft: 8 px up the block, centred on it."""
    p_panel(t, m)
    bearing(t, m['frame'], t.w // 2, t.h - 6)


def p_boss(t, m):
    """Bearing hung below the ring of the head."""
    plate(t, m['frame'])
    bearing(t, 'metal', t.w // 2, 3)
    for x in range(t.w):
        t.put(x, 0, m['frame'], 4)


def p_boss_in(t, m):
    t.fill('metal', lambda x, y: 1)
    t.px[1:5, 2:6] = 0


def p_skin(t, m):
    """Column panel. Stiles run on through the blocks and one rail marks each joint."""
    f = m['skin_frame']
    boards(t, m['skin'], 2, 1, t.w - 2, t.h - 1)
    for y in range(t.h):
        for x, step in ((0, 5), (1, 8), (t.w - 2, 6), (t.w - 1, 3)):
            t.put(x, y, f, step)
    for x in range(2, t.w - 2):
        t.put(x, 0, f, 7)
        t.put(x, t.h - 1, f, 3)


def p_mast(t, m):
    t.fill('iron', lambda x, y: 7 if x == 0 else 3)


def p_clamp(t, m):
    f = m['frame']
    strip(t, f) if min(t.w, t.h) <= 2 else plate(t, f)


def tray_frame(t, m):
    """Tray rim, light on the near edge."""
    strip(t, 'andesite')


def p_tray_steel(t, m):
    """Rollers in an andesite rim."""
    for y in range(t.h):
        for x in range(t.w):
            if x in (0, t.w - 1) or y == 0:
                t.put(x, y, 'andesite', 6 if x == 0 or y == 0 else 4)
            else:
                k = (y - 1) % 3
                t.put(x, y, 'metal' if k == 2 else 'andesite', (8, 6, 1)[k])


def p_tray_wood(t, m):
    """Wooden slats in an andesite rim."""
    for y in range(t.h):
        for x in range(t.w):
            if x in (0, t.w - 1) or y in (0, t.h - 1):
                t.put(x, y, 'andesite', 7 if x == 0 or y == 0 else 5)
            else:
                t.put(x, y, 'wood', (6, 4, 0)[(y - 1) % 3])


def p_tray_board(t, m):
    """Bare boards that run from the hinge to the lip."""
    boards(t, 'wood', 0, 0, t.w, t.h)
    for x in range(t.w):
        t.put(x, t.h - 1, 'wood', 1)


def p_tray_under(t, m):
    """Seen on the way back, when the tray hangs folded behind the column."""
    t.fill('andesite', lambda x, y: 2 if min(x, y, t.w - 1 - x, t.h - 1 - y) else 5)
    for y in (2, t.h - 3):
        for x in range(1, t.w - 1):
            t.put(x, y, 'andesite', 4)


def p_board_edge(t, m):
    t.fill('wood', lambda x, y: 3)


PAINT = {**STYLE.paint, **{k[2:]: v for k, v in list(globals().items()) if k.startswith('p_')}, 'tray_edge': tray_frame}
STUDY = Style(STYLE.ramps, STYLE.casings, PAINT)


# ------------------------------------------------------------------------------------- geometry
def skinned(y0, y1):
    """Channel whose outer plate widens into a casing panel."""
    return [
        *pair('plate', (1, y0, 7), (2, y1, 15), 'rail', drop='up down', west='skin', east='bed'),
        *(b for b in channel(y0, y1) if not b.name.startswith('plate')),
    ]


def mast(y0, y1):
    return pair('guide_mast', (1, y0, 11), (3, y1, 13), 'mast', drop='down')


def base(back=5):
    """Cabinet of the base. back is the height of its rear wall."""
    rear = {'south': 'panel' if back > 6 else 'frame'}
    return [
        box('foot', (0, 0, 0), (16, 2, 16), 'frame', up='pit', down='under'),
        box('front', (0, 2, 0), (16, 13, 1), 'frame', drop='down', north='panel', south='inner'),
        *pair('side', (0, 2, 1), (1, 13, 15), None, west='side', east='side_in', up='frame'),
        box('rear', (0, 2, 15), (16, back, 16), 'frame', drop='down', north='inner', **rear),
    ]


def head(canopy=False):
    parts = [
        box('ring_n', (0, 11, 0), (16, 13, 1), 'frame', down='shade', south='shade'),
        *pair('ring', (0, 11, 1), (1, 13, 15), 'frame', drop='north south', down='shade', east='shade'),
        box('ring_s', (0, 11, 15), (16, 13, 16), 'frame', down='shade', north='shade'),
        *pair('bearing', (0, 4, 4), (1, 11, 12), 'frame', drop='up', west='boss', east='boss_in', down='shade'),
        *mouth(),
    ]
    if canopy:
        parts += [*pair('post', (0, 13, 14), (1, 24, 16), 'frame', drop='up down'),
                  box('roof', (0, 24, 0), (16, 25, 16), 'frame', drop='north', up='roof', down='shade')]
    return parts


def tray(top, edge):
    return [
        box('bed', (4, 7.5, 2), (12, 8.5, 10), edge, drop='south', up=top, down='tray_under'),
        box('pin', (2, 7.5, 10), (14, 8.5, 11), 'pin'),
    ]


def tie(x=2):
    return box('tie', (x, 7, 11), (16 - x, 9, 12), 'frame', drop='east west')


OPTIONS = {
    # Casing skin on the outside of both tracks.
    'a': {
        'bottom': [*base(), *mouth(), *skinned(13, 16)],
        'middle': [*skinned(0, 16), tie()],
        'top_track': [*skinned(0, 17), *pair('cap', (1, 17, 7), (3, 18, 15), 'frame')],
        'top_port': head(), 'shelf': tray('tray_steel', 'tray_edge')},
    # Boards between the carrying run and the return. A casing frames them and covers the tracks.
    'b': {
        'bottom': [*base(), *mouth(), *channel(13, 16)],
        'middle': [*channel(0, 16), board(3, 16)],
        'top_track': [*track_end(), board(3, 13)],
        'top_port': head(), 'shelf': tray('tray_wood', 'tray_edge')},
    # Slim masts between two cabinets. The head gets a canopy.
    'c': {
        'bottom': [*base(13), *mouth(), *mast(9, 16)],
        'middle': [*mast(0, 16), tie(3), *pair('clamp', (0, 5, 10), (1, 11, 14), 'clamp', drop='east')],
        'top_track': mast(0, 14),
        'top_port': head(True), 'shelf': tray('tray_board', 'board_edge')},
    # The column of b between two closed cabinets that hide both turns. This is the one in the mod.
    'd': {**{name.split('/')[1]: boxes for name, boxes in COLUMN.items()}, 'shelf': SHELF},
}


def flap(name):
    return FLAP if name == 'd' else [box('flap', (2, 15, -1), (5, 23, 0), 'flap')]


def write(path, model):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(model, indent=1) + '\n', encoding='utf-8', newline='\n')


def export(name, parts):
    root = OUT / name / SPACE
    models, textures = root / 'models/block/conveyor_lift', root / 'textures/block/conveyor_lift'
    textures.mkdir(parents=True, exist_ok=True)
    main, small = Sheet(128, STUDY), Sheet(32, STUDY)
    for part, boxes in parts.items():
        register(small if part == 'shelf' else main, boxes)
    register(main, flap(name))
    main.pack(), small.pack()
    small.paint('default').save(textures / 'shelf.png')
    write(models / 'shelf.json', java_model(small, parts['shelf'], f'{SPACE}:block/conveyor_lift/shelf'))
    for casing in STUDY.casings:
        main.paint(casing).save(textures / f'{casing}.png')
        tail, sheet = '' if casing == 'default' else '_' + casing, f'{SPACE}:block/conveyor_lift/{casing}'
        for part, boxes in parts.items():
            if part != 'shelf':
                write(models / f'open/{part}{tail}.json', java_model(main, boxes, sheet))
        if not tail:
            write(models / 'flap.json', java_model(main, flap(name), sheet))
    return models


def verify(name, models):
    """Same clearances the mod's own models have to pass."""
    check.BLOCK, check.errors[:] = models, []
    for height, top in ((2, 'north'), (2, 'east'), (3, 'north'), (3, 'east'), (3, 'south'), (3, 'west')):
        check.check_coplanar(f'{name} {height} {top}', check.lift('open', height, top))
        check.check_cargo('open', height, top)
    for height, top in ((2, 'north'), (3, 'north'), (3, 'east'), (3, 'south')):
        check.check_motion('open', height, top)
    for part, boxes in OPTIONS[name].items():
        for b in boxes:
            values = (*b.a, *b.b)
            if part != 'shelf' and any(v != math.floor(v) for v in values):
                check.errors.append(f'{name}/{part}: {b.name} is off the grid')
    print(f'option {name}:', {p: len(b) for p, b in OPTIONS[name].items()}, 'errors:', len(check.errors))
    for e in check.errors:
        print('  ', e)
    return not check.errors


if __name__ == '__main__':
    results = [verify(name, export(name, parts)) for name, parts in OPTIONS.items()]
    sys.exit(not all(results))
