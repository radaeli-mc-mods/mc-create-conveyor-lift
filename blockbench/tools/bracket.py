"""Brackets on the segments between the ports: one clamp per side, in the wood or the metal of Create's brackets.

A plate lies against the wall beside the lift. On the open lift two jaws reach from it around the track,
in front and behind. They end at x = 3 and 4, outside of the trays (from 4) and the largest cargo (from 3.5)
in front, and beside the folded trays behind. The shell of an enclosed lift leaves room for the plate only.
Nothing starts below 4 px, where the cabinet of the base ends.
"""
from __future__ import annotations

from lift_kit import Style, pair
from open_lift import GRAIN, _ramp, wear

RAMPS = {
    'timber': _ramp('67502c 7e6237 967441 9f844d af8f55 b8945f c29d62'),
    'steel': _ramp('353535 363638 3b3b3c 3f4041 4a4a4b 525255 606063'),
    'fitting': _ramp('1a1919 404246 5a5c5f 7b7f85'),
}
MATERIALS = {'wooden': {'body': 'timber'}, 'metal': {'body': 'steel'}}


def tone(m, x, y):
    """Planks that run upwards, or steel with a slanted sheen."""
    if m['body'] == 'timber':
        return 1 if x % 4 == 3 else 3 + GRAIN[(y + 5 * (x // 4) + 3 * x) % len(GRAIN)]
    return 3 + 2 * ((x + y) % 11 in (0, 1, 3))


def p_plate(t, m):
    """Framed plate with a groove along its rim and a bolt in every corner."""
    body, w, h = m['body'], t.w, t.h
    for y in range(h):
        for x in range(w):
            rim = min(x, y, w - 1 - x, h - 1 - y)
            if rim == 0:
                step = 6 if y == 0 else 5 if x == 0 else 1 if y == h - 1 else 2
                step += min(0, wear(x + y))
            elif rim == 1:
                step = 0 if y == 1 or x == 1 else 4
            else:
                step = tone(m, x - 2, y)
            t.put(x, y, body, step)
    for x, y in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
        t.put(x, y, 'fitting', 3)


def p_edge(t, m):
    t.fill(m['body'], lambda x, y: (5 if y == 0 else 2) + min(0, wear(x + 2 * y)))


def p_jaw(t, m):
    """Jaw around the track, with a bolt through its middle."""
    def step(x, y):
        return 6 if y == 0 else 1 if y == t.h - 1 else tone(m, x, y) + (x == 0)
    t.fill(m['body'], step)
    y = t.h // 2 - 1
    for x in range(max(0, t.w // 2 - 1), t.w // 2 + 1):
        t.put(x, y, 'fitting', 3)
        t.put(x, y + 1, 'fitting', 0)


STYLE = Style(RAMPS, MATERIALS, {k[2:]: v for k, v in list(globals().items()) if k.startswith('p_')})


def plate():
    return pair('plate', (0, 4, 6), (1, 14, 16), 'edge', west='plate', east='plate')


def jaws():
    return [
        *pair('jaw_front', (1, 6, 7), (3, 12, 9), 'jaw', drop='west south', up='edge', down='edge'),
        *pair('jaw_back', (1, 6, 15), (4, 12, 16), 'jaw', drop='west', up='edge', down='edge'),
    ]


MODELS = {'bracket/open': [*plate(), *jaws()], 'bracket/closed': plate()}
