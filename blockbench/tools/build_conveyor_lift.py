"""Builds the Conveyor Lift textures, Java models, blockstates, Blockbench sources and review scenes.

    python blockbench/tools/build_conveyor_lift.py            assets and .bbmodel files
    python blockbench/tools/build_conveyor_lift.py --scenes   also the review scenes and the manifest

Models face north: the mouth points to -Z and the trays return behind the tracks, at +Z. The tray
path comes from ConveyorLiftCircuit.java. Resource names follow docs/asset-contract.md.
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

from lift_kit import CASINGS, Sheet, bbmodel, box, java_model, pair, register

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'common/src/main/resources/assets/create_conveyor_lift'
SOURCES = ROOT / 'blockbench'
MODEL = 'create_conveyor_lift:block/conveyor_lift/'
PARTICLE = {
    'default': 'create:block/industrial_iron_block',
    'andesite': 'create:block/andesite_casing',
    'brass': 'create:block/brass_casing',
}


# ------------------------------------------------------------------------------------- tracks
def tracks(y0, y1, foot=False, head=False):
    """The two fixed tracks. Pins climb between the front guide and the web and return behind it."""
    plate = (2 if foot else y0, 16 if head else y1)
    guide = (8 if foot else y0, 15 if head else y1)
    web = (8 if foot else y0, 15 if head else y1)
    ends = ('' if head else 'up ') + ('' if foot else 'down ')
    parts = [
        *pair('track', (.5, plate[0], 9), (1.5, plate[1], 15), 'post', drop='up down', west='beam', east='channel'),
        *pair('guide_front', (1.5, guide[0], 9), (3, guide[1], 10), 'guide', drop=ends + 'west'),
        *pair('guide_web', (1.5, web[0], 11), (3, web[1], 13), 'guide', drop=ends + 'west'),
        *pair('guide_back', (1.5, guide[0], 14), (3, guide[1], 15), 'guide', drop=ends + 'west'),
    ]
    if head:
        parts += [
            *pair('track_shoulder_n', (.5, 16, 9), (1.5, 16.5, 10), 'trim', drop='down south'),
            *pair('track_shoulder_s', (.5, 16, 14), (1.5, 16.5, 15), 'trim', drop='down north'),
            *pair('track_cap', (.5, 16, 10), (1.5, 17.5, 14), 'trim', drop='down', east='channel'),
            *pair('track_crown', (1.5, 16.75, 10), (3, 17.5, 14), 'trim', drop='west'),
        ]
    if foot:
        parts += pair('track_heel', (1.5, 5.25, 10), (3, 6.25, 14), 'guide', drop='west')
    return parts


def tie():
    """Cross member between the runs: behind the cargo, in front of the returning trays."""
    return [
        box('tie', (3, 7, 11.5), (13, 9, 12.25), 'trim', drop='east west', south='trim_dark'),
        *pair('clamp', (0, 6, 10), (.5, 10, 14), 'trim', drop='east'),
    ]


# -------------------------------------------------------------------------------------- mouth
def mouth():
    """Hood shared by both ends. It overhangs the last two pixels of the belt it docks to."""
    return [
        *pair('jamb', (0, 13, -2), (2, 23, 1), 'trim', drop='up', north='jamb_m', east='rubber'),
        *pair('skirt', (0, 10, -2), (1, 13, 0), 'trim', drop='up south', down='trim_dark'),
        *pair('cheek', (.25, 13, 1), (1.25, 23.5, 4), 'post', drop='north down', east='trim_dark', up='trim'),
        box('lintel', (0, 23, -2), (16, 25, 1), 'trim', north='lintel', down='trim_dark'),
    ]


def bearing(depth, top):
    """Raised frame around the shaft."""
    parts = [
        *pair('bearing_n', (0, 4, 4), (depth, top, 5), 'trim', drop='up east'),
        *pair('bearing_s', (0, 4, 11), (depth, top, 12), 'trim', drop='up east'),
        *pair('bearing_d', (0, 4, 5), (depth, 5, 11), 'trim', drop='north south east'),
    ]
    return parts


# --------------------------------------------------------------------------------------- ends
def base(closed):
    parts = [
        box('foot', (0, 0, 0), (16, 2, 16), 'trim', up='pit', down='under'),
        *pair('leg_n', (0, 2, 0), (2, 13, 2), 'trim', drop='down'),
        box('sill', (2, 11, 0), (14, 13, 1.5), 'rubber', drop='east west', down='trim_dark', south='inner'),
        box('panel_n', (2, 2, 1), (14, 11, 1.5), None, north='panel', south='inner'),
        *pair('plate', (.25, 2, 2), (1, 13, 14), None, west='side', east='inner', south='trim_dark'),
        *pair('rim', (0, 11, 2), (1, 13, 14), 'trim', drop='north east', down='trim_dark'),
        *bearing(.75, 11),
        *mouth(),
        *tracks(2, 16, foot=True),
    ]
    if not closed:
        return parts + [box('guard', (3, 2, 14.25), (13, 4, 15), 'trim', drop='down east west', north='inner')]
    return parts + [
        *pair('leg_s', (0, 2, 14.25), (2, 13, 16), 'trim', drop='down'),
        box('panel_s', (2, 2, 15), (14, 11, 15.5), None, south='panel', north='inner'),
        box('rim_s', (2, 11, 14.25), (14, 13, 16), 'trim', drop='east west', down='trim_dark', north='inner'),
        *pair('wall', (1, 13, 4), (1.5, 16, 9), None, west='trim_dark', east='inner'),
        box('duct', (3, 13, 14.25), (13, 16, 14.75), None, south='trim_dark', north='inner'),
        *strap(front=False),
    ]


def open_head():
    """Port of the open lift. It turns on its own, so it only touches the tracks through the ring."""
    return [
        box('sill', (2, 11, 0), (14, 13, 1), 'rubber', drop='east west', down='trim_dark'),
        *pair('stop', (0, 11, 0), (2, 13, 1), 'trim', down='trim_dark'),
        *pair('ring', (0, 11, 1), (1, 13, 15), 'trim', drop='north south', down='trim_dark'),
        box('ring_s', (0, 11, 15), (16, 13, 16), 'trim', down='trim_dark'),
        *bearing(1.5, 11),
        *pair('bore', (.4, 5, 5), (.95, 11, 11), None, west='bearing', east='trim_dark'),
        *mouth(),
        box('visor', (.25, 23.5, 1), (15.75, 24.5, 4), 'trim', drop='north', down='trim_dark'),
    ]


def closed_head(hood=False):
    """Closed cap over the turn. It hides the tracks, so it only follows the port.

    hood: the head of a two block lift. Its walls start above the bottom mouth, and closed_hood_walls
    fills the three sides that have none.
    """
    y = 9 if hood else 0
    parts = [
        *pair('leg_n', (.125, 0, .125), (2.125, 13, 2.125), 'trim', drop='up'),
        *pair('leg_s', (.125, 0, 13.875), (2.125, 23.5, 15.875), 'trim', drop='up'),
        box('wall_n', (2, y, .5), (14, 11, .9), None, north='panel', south='inner', down='trim_dark'),
        box('wall_s', (2, y, 15.1), (14, 23.5, 15.5), None, south='brace', north='inner', down='trim_dark'),
        *pair('wall_low', (.5, y, 2), (.9, 13, 14), None, west='panel', east='inner', down='trim_dark'),
        *pair('wall_high', (.5, 13, 1), (.9, 23.5, 14), None, west='brace', east='inner'),
        box('sill', (2, 11, 0), (14, 13, 1.5), 'rubber', drop='east west', down='trim_dark', south='inner'),
        box('roof', (0, 23.5, 1), (16, 25, 16), 'trim', drop='north', up='roof', down='under'),
        box('hatch', (4, 25, 5), (12, 26, 13), 'trim', drop='down', up='hatch'),
        *bearing(1, 11),
        *pair('bearing_u', (0, 11, 4), (1, 12, 12), 'trim', drop='east'),
        *pair('bore', (.4, 5, 5), (.8, 11, 11), None, west='bearing'),
    ]
    return parts + [b for b in mouth() if not b.name.startswith('cheek')]


def closed_hood_walls():
    return [
        box('low_s', (2, 0, 15.1), (14, 9, 15.5), None, south='panel', north='inner'),
        *pair('low', (.5, 0, 2), (.9, 9, 14), None, west='panel', east='inner'),
    ]


# ------------------------------------------------------------------------------------- column
def strap(front=True):
    """Trim band at the joint between two blocks. It wraps the cabin and the return duct apart."""
    parts = [
        *pair('strap', (0, 14, 1), (1, 16, 9), 'trim', drop='east', down='trim_dark'),
        *pair('strap_duct', (0, 14, 13), (1, 16, 15), 'trim', drop='east', down='trim_dark'),
        box('strap_s', (0, 14, 15), (16, 16, 16), 'trim', down='trim_dark'),
    ]
    if front:
        parts.append(box('strap_n', (0, 14, 0), (16, 16, 1), 'trim', down='trim_dark'))
    return parts


def open_middle():
    return [*tracks(0, 16), *tie()]


def closed_middle(face, back, hood=False):
    """The open column with a cabin around the carrying run and a cover over the return run.

    hood: the block above the bottom, whose front gives way to the mouth that reaches up into it.
    """
    return [
        *tracks(0, 16), *tie(),
        *pair('post', (1, 0, 1), (3, 16, 3), 'trim_dark', drop='up down', north='post', west='post_m'),
        box('front', (3, 7 if hood else 0, 1.25), (13, 16, 1.75), None, north=face, south=back, down='trim_dark'),
        *pair('cabin', (1.25, 0, 3), (1.75, 16, 9), None, west=face, east=back),
        box('duct', (3, 0, 14.25), (13, 16, 14.75), None, south='duct', north='duct_in'),
        *strap(),
    ]


# --------------------------------------------------------------------------------- moving parts
def shelf():
    """Hinged on (8, 8, 10.5). Surface at y 8.5."""
    return [
        box('bed', (4, 7, 3), (12, 7.5, 10), None, up='shelf_bed', down='shelf_under'),
        box('bar_front', (4, 7, 2), (12, 8, 3), 'shelf_frame', drop='east west'),
        box('bar_back', (4, 7, 10), (12, 8, 11), 'shelf_frame', drop='east west'),
        *pair('arm', (3.25, 7, 2), (4, 8.5, 11), 'shelf_frame'),
        *[box(f'roller_{i}', (4, 7.5, z), (12, 8.5, z + 1), 'roller', drop='east west down')
          for i, z in enumerate((3, 5, 7, 9))],
        *pair('pin', (2, 7.5, 10), (3.25, 8.5, 11), 'pin', drop='east'),
    ]


def flap():
    """One of four strips. Hinged on (y 23, z -0.75); the others sit 3 px further east."""
    return [box('flap', (2, 15, -1), (5, 23, -.5), 'flap')]


# -------------------------------------------------------------------------------------- items
def enclosed_item():
    """A squat miniature: at inventory size a full column would be a few pixels wide."""
    p = [
        box('foot', (2, 0, 3), (14, 1, 15), 'trim', down='under'),
        box('base', (3, 1, 4), (13, 5, 14), 'panel', drop='down', up='trim'),
        *pair('shaft', (2, 2, 8), (3, 4, 10), 'pin_steel', drop='east'),
    ]
    for name, y in (('low', 5), ('high', 11)):
        p += [
            *pair(f'{name}_jamb', (3, y, 2), (4, y + 3, 5), 'trim', drop='up', east='rubber'),
            box(f'{name}_sill', (3, y - 1, 2), (13, y, 4), 'rubber', down='trim_dark'),
            box(f'{name}_flap', (4, y, 3), (12, y + 3, 3.5), 'flap', drop='up'),
        ]
    return p + [
        box('low_lintel', (3, 8, 2), (13, 9, 5), 'trim', down='trim_dark'),
        *pair('post_n', (4, 5, 5), (5, 10, 6), 'post', drop='up down'),
        *pair('track', (3.5, 5, 10), (4.5, 10, 13), 'post', drop='up down'),
        *pair('glass', (4.25, 5, 6), (4.75, 10, 10), 'glass', drop='up down north south'),
        box('duct', (4.5, 5, 12), (11.5, 10, 12.5), 'panel', drop='up down east west'),
        box('shelf', (5, 7, 6), (11, 8, 10), 'shelf_frame', up='roller'),
        box('collar', (3, 10, 4), (13, 11, 14), 'trim'),
        box('head', (4, 11, 5), (12, 14, 13), 'panel', drop='up down'),
        box('roof', (3, 14, 2), (13, 16, 14), 'trim', up='roof', down='under'),
    ]


def open_item():
    """Mouths on opposite sides, so the icon shows the tracks and a tray between them."""
    return [
        box('foot', (2, 0, 2), (14, 1, 14), 'trim', down='under'),
        box('base', (3, 1, 3), (13, 4, 13), 'panel', drop='down', up='trim'),
        *pair('shaft', (2, 1.5, 7), (3, 3.5, 9), 'pin_steel', drop='east'),
        *pair('low_jamb', (3, 4, 1), (4, 7, 4), 'trim', drop='up', east='rubber'),
        box('low_sill', (3, 3, 1), (13, 4, 3), 'rubber', down='trim_dark'),
        box('low_flap', (4, 4, 2), (12, 7, 2.5), 'flap', drop='up'),
        box('low_lintel', (3, 7, 1), (13, 8, 4), 'trim', down='trim_dark'),
        *pair('track', (3, 4, 8), (4, 16, 12), 'post', drop='down', up='trim'),
        *pair('guide', (4, 4, 9.5), (5, 15, 10.5), 'guide', drop='down west'),
        box('tray', (4.5, 10, 2.5), (11.5, 11, 9.5), 'shelf_frame', up='roller'),
        box('tray_back', (5, 4.5, 11), (11, 9.5, 12), 'shelf_frame', south='roller'),
        *pair('high_jamb', (3, 11, 12), (4, 14, 15), 'trim', drop='up', east='rubber'),
        box('high_sill', (3, 10, 12), (13, 11, 15), 'rubber', down='trim_dark'),
        box('high_flap', (4, 11, 13.5), (12, 14, 14), 'flap', drop='up'),
        box('high_lintel', (3, 14, 12), (13, 15, 15), 'trim', down='trim_dark'),
    ]


COLUMN = {
    'open/bottom': base(False),
    'open/middle': open_middle(),
    'open/top_track': tracks(0, 16, head=True),
    'open/top_port': open_head(),
    'closed/bottom': base(True),
    'closed/middle_window': closed_middle('window', 'window'),
    'closed/middle': closed_middle('panel_collar', 'inner'),
    'closed/middle_window_hood': closed_middle('window', 'window', hood=True),
    'closed/middle_hood': closed_middle('panel_collar', 'inner', hood=True),
    'closed/top': closed_head(),
    'closed/top_hood': closed_head(hood=True),
    'closed/top_hood_walls': closed_hood_walls(),
}
TRAY = {'shelf': (shelf(), (8, 8, 10.5)), 'flap': (flap(), (8, 23, -.75))}
ITEMS = {'conveyor_lift': open_item(), 'enclosed_conveyor_lift': enclosed_item()}
FACINGS = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + '\n', encoding='utf-8', newline='\n')


def cull(model, *rules):
    """The foot rests on the block below; nothing else can be hidden by a neighbour."""
    for name, side in rules:
        next(e for e in model['elements'] if e['name'] == name)['faces'][side]['cullface'] = side
    return model


def blockstates():
    """Tracks follow the bottom of the lift and ports turn on their own, so a top can be two models."""
    def rules(*parts):
        out = []
        for name, facing, when in parts:
            for casing in ('none', 'andesite', 'brass'):
                for side, y in FACINGS.items():
                    model = {'model': MODEL + name + ('' if casing == 'none' else '_' + casing)}
                    out.append({'when': {**when, facing: side, 'casing': casing}, 'apply': {**model, 'y': y} if y else model})
        return {'multipart': out}

    write_json(ASSETS / 'blockstates/conveyor_lift.json', rules(
        ('open/bottom', 'facing', {'part': 'bottom'}),
        ('open/middle', 'facing', {'part': 'middle'}),
        ('open/top_track', 'track', {'part': 'top'}),
        ('open/top_port', 'facing', {'part': 'top'})))
    write_json(ASSETS / 'blockstates/enclosed_conveyor_lift.json', rules(
        ('closed/bottom', 'facing', {'part': 'bottom'}),
        ('closed/middle_window', 'facing', {'part': 'middle', 'window': 'true', 'hood': 'false'}),
        ('closed/middle', 'facing', {'part': 'middle', 'window': 'false', 'hood': 'false'}),
        ('closed/middle_window_hood', 'facing', {'part': 'middle', 'window': 'true', 'hood': 'true'}),
        ('closed/middle_hood', 'facing', {'part': 'middle', 'window': 'false', 'hood': 'true'}),
        ('closed/top', 'facing', {'part': 'top', 'hood': 'false'}),
        ('closed/top_hood', 'facing', {'part': 'top', 'hood': 'true'}),
        ('closed/top_hood_walls', 'track', {'part': 'top', 'hood': 'true'})))


def build():
    tex_dir, model_dir = ASSETS / 'textures/block/conveyor_lift', ASSETS / 'models/block/conveyor_lift'
    tex_dir.mkdir(parents=True, exist_ok=True)
    SOURCES.mkdir(exist_ok=True)

    column, tray, mini = Sheet(128), Sheet(32), Sheet(64)
    for boxes in COLUMN.values():
        register(column, boxes)
    for boxes, _ in TRAY.values():
        register(tray, boxes)
    for boxes in ITEMS.values():
        register(mini, boxes)
    used = {'column': column.pack(), 'shelf': tray.pack(), 'item': mini.pack()}

    skins = {c: column.paint(c) for c in CASINGS}
    for casing, img in skins.items():
        img.save(tex_dir / f'{casing}.png', optimize=True)
    tray_img, item_img = tray.paint('default'), mini.paint('default')
    tray_img.save(tex_dir / 'shelf.png', optimize=True)
    item_img.save(tex_dir / 'item.png', optimize=True)

    for name, boxes in COLUMN.items():
        model = java_model(column, boxes, MODEL + 'default', render_type='minecraft:cutout')
        model['textures']['particle'] = PARTICLE['default']
        if name.endswith('/bottom'):
            cull(model, ('foot', 'down'))
        write_json(model_dir / f'{name}.json', model)
        for casing in ('andesite', 'brass'):
            write_json(model_dir / f'{name}_{casing}.json', {
                'parent': MODEL + name, 'textures': {'0': MODEL + casing, 'particle': PARTICLE[casing]}})
        source = 'conveyor_lift_' + name.replace('/', '_')
        write_json(SOURCES / f'{source}.bbmodel', bbmodel(source, column, boxes, skins['default']))

    for name, (boxes, origin) in TRAY.items():
        model = java_model(tray, boxes, MODEL + 'shelf')
        model['textures']['particle'] = PARTICLE['default']
        write_json(model_dir / f'{name}.json', model)
        write_json(SOURCES / f'conveyor_lift_{name}.bbmodel',
                   bbmodel(f'conveyor_lift_{name}', tray, boxes, tray_img, origin=origin))

    # Same axis and texture as Create's half shaft, cut to the depth of the bearing.
    write_json(model_dir / 'shaft_stub.json', {
        'parent': 'block/block',
        'textures': {'0': 'create:block/axis', '1': 'create:block/axis_top', 'particle': 'create:block/axis'},
        'elements': [{'name': 'stub', 'from': [6, 6, 14.5], 'to': [10, 10, 16], 'faces': {
            'east': {'uv': [6, 0, 10, 1.5], 'rotation': 270, 'texture': '#0'},
            'south': {'uv': [6, 6, 10, 10], 'texture': '#1'},
            'west': {'uv': [6, 0, 10, 1.5], 'rotation': 90, 'texture': '#0'},
            'up': {'uv': [6, 0, 10, 1.5], 'rotation': 180, 'texture': '#0'},
            'down': {'uv': [6, 0, 10, 1.5], 'texture': '#0'}}}]})

    for name, boxes in ITEMS.items():
        model = java_model(mini, boxes, MODEL + 'item', render_type='minecraft:cutout')
        model['textures']['particle'] = PARTICLE['default']
        write_json(ASSETS / f'models/item/{name}.json', model)
        write_json(SOURCES / f'{name}_item.bbmodel', bbmodel(f'{name}_item', mini, boxes, item_img))
    blockstates()

    for name, boxes in {**COLUMN, **{k: v[0] for k, v in TRAY.items()}, **ITEMS}.items():
        print(f'{name}: {len(boxes)} cubes, {sum(len(b.faces) for b in boxes)} faces')
    print('sheet use:', used)


if __name__ == '__main__':
    build()
    if '--scenes' in sys.argv:
        from scenes import build_scenes
        build_scenes()
