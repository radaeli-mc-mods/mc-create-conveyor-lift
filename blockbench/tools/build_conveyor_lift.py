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

import bracket
import closed_lift
import open_lift
from lift_kit import Sheet, bbmodel, java_model, register

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'common/src/main/resources/assets/create_conveyor_lift'
SOURCES = ROOT / 'blockbench'
MODEL = 'create_conveyor_lift:block/conveyor_lift/'
PARTICLE = {
    'default': 'create:block/andesite_casing',      # andesite and wood already without a casing
    'andesite': 'create:block/andesite_casing',
    'brass': 'create:block/brass_casing',
    'copper': 'create:block/copper_casing',
    'industrial_iron': 'create:block/industrial_iron_block',
    'weathered_iron': 'create:block/weathered_iron_block',
    'railway': 'create:block/railway_casing',
}
CASINGS = [c for c in open_lift.CASINGS if c != 'default']
LIFTS = {'open': open_lift, 'closed': closed_lift}
TRAY = {'shelf': (open_lift.SHELF, (8, 8, 10.5)), 'flap': (open_lift.FLAP, (8, 23, -.75))}      # shared by both lifts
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
    def rules(style, *parts):
        out = [{'when': {'part': 'middle', 'bracket': material, 'facing': side},
                'apply': {'model': f'{MODEL}bracket/{style}_{material}', **({'y': y} if y else {})}}
               for material in bracket.MATERIALS for side, y in FACINGS.items()]
        for name, facing, when in parts:
            for casing in ('none', *CASINGS):
                for side, y in FACINGS.items():
                    model = {'model': MODEL + name + ('' if casing == 'none' else '_' + casing)}
                    on = {**when, facing: side, 'casing': casing}
                    if 'facing' in when:          # angles between the top mouth and the tracks
                        on['facing'] = '|'.join(f for f, turn in FACINGS.items() if (turn - y) % 360 in when['facing'])
                    out.append({'when': on, 'apply': {**model, 'y': y} if y else model})
        return {'multipart': out}

    # Where a segment ends: on the hood of the base, on a segment with another skin, or nowhere.
    ends = (('', {'hood': 'false', 'joint': 'false'}), ('_hood', {'hood': 'true'}), ('_joint', {'hood': 'false', 'joint': 'true'}))
    tracks = [('open/top_track' + end, 'track', {'part': 'top', **when}) for end, when in ends]
    write_json(ASSETS / 'blockstates/conveyor_lift.json', rules(
        'open', ('open/bottom', 'facing', {'part': 'bottom'}),
        *[('open/middle' + end, 'facing', {'part': 'middle', **when}) for end, when in ends],
        *tracks,
        ('open/top_port', 'facing', {'part': 'top'})))
    write_json(ASSETS / 'blockstates/enclosed_conveyor_lift.json', rules(
        'closed', ('closed/bottom', 'facing', {'part': 'bottom'}),
        *[('closed/middle' + glass + end, 'facing', {'part': 'middle', 'window': flag, **when})
          for glass, flag in (('_window', 'true'), ('', 'false')) for end, when in ends],
        *tracks,
        ('closed/top', 'facing', {'part': 'top', 'hood': 'false'}),
        ('closed/top_hood', 'facing', {'part': 'top', 'hood': 'true'}),
        ('closed/top_hood_walls', 'track', {'part': 'top', 'hood': 'true', 'facing': (0, 180)}),
        ('closed/top_hood_flanks', 'track', {'part': 'top', 'hood': 'true', 'facing': (90, 270)})))
    # The solid block around the upper part of a head. The lift draws it, so this one only has particles.
    write_json(ASSETS / 'blockstates/lift_head.json', {'variants': {'': {'model': MODEL + 'lift_head'}}})


def build():
    tex_dir, model_dir = ASSETS / 'textures/block/conveyor_lift', ASSETS / 'models/block/conveyor_lift'
    tex_dir.mkdir(parents=True, exist_ok=True)
    SOURCES.mkdir(exist_ok=True)

    used = {}

    def sheet(name, size, models, style):
        """Packs the faces of a group of models. Returns the sheet; its textures are saved by skin()."""
        out = Sheet(size, style)
        for boxes in models:
            register(out, boxes)
        used[name] = out.pack()
        return out

    def skin(source, texture, casing='default'):
        img = source.paint(casing)
        (tex_dir / texture).parent.mkdir(parents=True, exist_ok=True)
        img.save(tex_dir / f'{texture}.png', optimize=True)
        return img

    for folder, lift in LIFTS.items():
        faces = sheet(folder, 128, lift.COLUMN.values(), lift.STYLE)
        skins = {c: skin(faces, f'{folder}/{c}', c) for c in lift.STYLE.casings}
        for name, boxes in lift.COLUMN.items():
            model = java_model(faces, boxes, f'{MODEL}{folder}/default', render_type='minecraft:cutout')
            model['textures']['particle'] = PARTICLE['default']
            if name.endswith('/bottom'):
                cull(model, ('foot', 'down'))
            write_json(model_dir / f'{name}.json', model)
            for casing in CASINGS:
                write_json(model_dir / f'{name}_{casing}.json', {
                    'parent': MODEL + name, 'textures': {'0': f'{MODEL}{folder}/{casing}', 'particle': PARTICLE[casing]}})
            source = 'conveyor_lift_' + name.replace('/', '_')
            write_json(SOURCES / f'{source}.bbmodel', bbmodel(source, faces, boxes, skins['default']))

    tray = sheet('shelf', 32, [boxes for boxes, _ in TRAY.values()], open_lift.STYLE)
    tray_img = skin(tray, 'shelf')
    for name, (boxes, origin) in TRAY.items():
        model = java_model(tray, boxes, MODEL + 'shelf')
        model['textures']['particle'] = 'create:block/industrial_iron_block'
        write_json(model_dir / f'{name}.json', model)
        write_json(SOURCES / f'conveyor_lift_{name}.bbmodel',
                   bbmodel(f'conveyor_lift_{name}', tray, boxes, tray_img, origin=origin))

    clamps = sheet('bracket', 32, bracket.MODELS.values(), bracket.STYLE)
    clamp_img = {material: skin(clamps, f'bracket/{material}', material) for material in bracket.MATERIALS}
    for name, boxes in bracket.MODELS.items():
        for material, img in clamp_img.items():
            model = java_model(clamps, boxes, f'{MODEL}bracket/{material}')
            model['textures']['particle'] = f'create:block/bracket_plate_{material}'
            write_json(model_dir / f'{name}_{material}.json', model)
            source = f"conveyor_lift_{name.replace('/', '_')}_{material}"
            write_json(SOURCES / f'{source}.bbmodel', bbmodel(source, clamps, boxes, img))

    write_json(model_dir / 'lift_head.json', {'textures': {'particle': PARTICLE['default']}})

    # Same axis and texture as Create's half shaft, cut to the depth of the recess around it.
    write_json(model_dir / 'shaft_stub.json', {
        'parent': 'block/block',
        'textures': {'0': 'create:block/axis', '1': 'create:block/axis_top', 'particle': 'create:block/axis'},
        'elements': [{'name': 'stub', 'from': [6, 6, 15], 'to': [10, 10, 16], 'faces': {
            'east': {'uv': [6, 0, 10, 1], 'rotation': 270, 'texture': '#0'},
            'south': {'uv': [6, 6, 10, 10], 'texture': '#1'},
            'west': {'uv': [6, 0, 10, 1], 'rotation': 90, 'texture': '#0'},
            'up': {'uv': [6, 0, 10, 1], 'rotation': 180, 'texture': '#0'},
            'down': {'uv': [6, 0, 10, 1], 'texture': '#0'}}}]})

    for folder, lift in LIFTS.items():
        name, texture, boxes = ('' if folder == 'open' else 'enclosed_') + 'conveyor_lift', f'{folder}/item', lift.ITEM
        mini = sheet(texture, 64, [boxes], lift.STYLE)
        item_img = skin(mini, texture)
        model = java_model(mini, boxes, MODEL + texture, render_type='minecraft:cutout')
        model['textures']['particle'] = PARTICLE['default']
        write_json(ASSETS / f'models/item/{name}.json', model)
        write_json(SOURCES / f'{name}_item.bbmodel', bbmodel(f'{name}_item', mini, boxes, item_img))
    blockstates()

    for name, boxes in {**open_lift.COLUMN, **closed_lift.COLUMN, **{k: v[0] for k, v in TRAY.items()}}.items():
        print(f'{name}: {len(boxes)} cubes, {sum(len(b.faces) for b in boxes)} faces')
    print('sheet use:', used)


if __name__ == '__main__':
    build()
    if '--scenes' in sys.argv:
        from scenes import build_scenes
        build_scenes()
