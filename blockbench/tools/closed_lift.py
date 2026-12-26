"""Enclosed lift: the open lift with a glazed or boarded shell around its column and a full head.

The base, the column, the trays and the turn at the top are the ones in open_lift.py. The shell is one
pixel narrower than the cabinets on both sides, so the column still reads as a shaft between them.
"""
from __future__ import annotations

import open_lift
from lift_kit import Style, box, pair
from open_lift import bearing, bevel, board, boards, cabinet_base, channel, mouth, p_inner, p_shade, rail, wear

GLINT = (('andesite', 8), ('andesite', 6))      # the only mark on the glass


# ------------------------------------------------------------------------------------- painters
def shell(t, m):
    """Frame of one segment. Stiles run on through the blocks and one rail marks each joint."""
    f, n = m['skin_frame'], 2 if t.w > 10 else 1
    for y in range(t.h):
        if n == 1:
            t.put(0, y, f, 7 + min(0, wear(y)))
            t.put(t.w - 1, y, f, 2 + (wear(y, 2) > 0))
            continue
        for x, step in ((0, 2 + (wear(y, 1) > 0)), (1, 8 + min(0, wear(y))), (t.w - 2, 5 + min(0, wear(y, 2))), (t.w - 1, 1)):
            t.put(x, y, f, step)
    for x in range(n, t.w - n):
        t.put(x, 0, f, 7 + wear(x, 1))
        t.put(x, t.h - 1, f, 3 + (wear(x, 2) > 0))
    return n


def p_shell_wall(t, m):
    n = shell(t, m)
    boards(t, m['skin'], n, 1, t.w - n, t.h - 1)


def p_shell_glass(t, m):
    """Open frame with a short glint in its upper left corner."""
    n = shell(t, m)
    for x, y, k in ((2, 4, 0), (3, 3, 0), (4, 2, 0), (3, 5, 1), (4, 4, 1), (5, 3, 1)):
        if n + x < t.w - n and y < t.h - 2:
            t.put(n + x - 1, y, *GLINT[k])


def p_shell_in(t, m):
    p_inner(t, m)


def p_glass_in(t, m):
    n = 2 if t.w > 10 else 1
    p_shade(t, m)
    t.px[1:t.h - 1, n:t.w - n] = 0


def slot(t):
    return 4, 3, t.w - 4, t.h - 3


def p_shell_slot(t, m):
    """Cover of the return run, with the slot that shows the trays coming back."""
    p_shell_wall(t, m)
    x0, y0, x1, y1 = slot(t)
    for y in range(y0 - 1, y1 + 1):
        for x in range(x0 - 1, x1 + 1):
            t.put(x, y, m['skin_frame'], 1 if y == y0 - 1 or x == x0 - 1 else 7 + min(0, wear(x + y)))
    t.px[y0:y1, x0:x1] = 0


def p_slot_in(t, m):
    p_inner(t, m)
    x0, y0, x1, y1 = slot(t)
    t.px[y0:y1, x0:x1] = 0


def head_wall(t, m):
    """Wall of the full head: boards laid across under the roof, a rail at the mouth sill, boards below it."""
    f = m['frame']
    bevel(t, f, 0, 0, t.w, t.h)
    boards(t, m['panel'], 2, 2, t.w - 2, 11, across=True)
    boards(t, m['panel'], 2, 13, t.w - 2, t.h - 2)
    rail(t, f, 11, 1, t.w - 1)


def p_full_wall(t, m):
    head_wall(t, m)


def p_full_side(t, m):
    head_wall(t, m)
    bearing(t, m['frame'], t.w // 2, 16)


def p_full_side_in(t, m):
    p_inner(t, m)
    t.px[14:18, t.w // 2 - 2:t.w // 2 + 2] = 0


def p_full_front(t, m):
    bevel(t, m['frame'], 0, 0, t.w, t.h)
    boards(t, m['panel'], 2, 2, t.w - 2, t.h - 2)


def p_mini_glass(t, m):
    """Column of the item: frame, dark shaft, the tray in the middle and the glint."""
    f = m['frame']
    t.fill('iron', lambda x, y: 1)
    for x in range(t.w):
        t.put(x, t.h // 2, 'iron', 7)
    for y in range(t.h):
        t.put(0, y, f, 7)
        t.put(t.w - 1, y, f, 3)
    t.put(2, 1, *GLINT[0])
    t.put(1, 2, *GLINT[0])


STYLE = Style(open_lift.RAMPS, open_lift.CASINGS,
              {**open_lift.STYLE.paint, **{k[2:]: v for k, v in list(globals().items()) if k.startswith('p_')}})


# ------------------------------------------------------------------------------------- geometry
def middle(face, back, hood=False):
    """hood: the segment above the base, where the base cabinet takes 4 px and the mouth 7."""
    front, wall = (7, 4) if hood else (0, 0)
    return [
        *channel(0, 16), board(3, 16),
        box('front', (1, front, 0), (15, 16, 1), 'shell_edge', drop='up' if hood else 'up down', north=face, south=back),
        *pair('cabin', (1, wall, 1), (2, 16, 9), None, west=face, east=back, up='shade'),
        box('duct', (1, wall, 15), (15, 16, 16), 'shell_edge', drop='up down', south='shell_slot', north='slot_in'),
    ]


def p_shell_edge(t, m):
    """The pixel the front and the back of the shell stand out over its sides."""
    t.fill(m['skin_frame'], lambda x, y: (4 if x else 6) + min(0, wear(y)))


STYLE.paint['shell_edge'] = p_shell_edge


def head():
    """Closed cap over the whole top block. It turns with the mouth; the channels inside follow the base."""
    return [
        box('front', (0, 0, 0), (16, 13, 1), 'frame', north='full_front', south='inner', down='shade'),
        *pair('side', (0, 0, 1), (1, 24, 15), None, west='full_side', east='full_side_in', down='shade'),
        box('rear', (0, 0, 15), (16, 24, 16), 'frame', drop='up', south='full_wall', north='inner', down='shade'),
        *mouth(),
        *pair('cheek', (0, 23, 0), (1, 24, 1), 'frame', drop='up down north'),
        box('roof', (0, 24, 0), (16, 25, 16), 'frame', drop='north', up='roof', down='shade'),
    ]


def hood_walls():
    """Two blocks of height: closes the 5 px between both cabinets, around the bearings that hang there."""
    return [
        *pair('post_n', (0, 4, 1), (1, 9, 4), 'frame', drop='up down'),
        *pair('post_s', (0, 4, 12), (1, 9, 15), 'frame', drop='up down south'),
        *pair('cabin', (1, 4, 1), (2, 9, 9), None, west='shell_wall', east='inner', north='shade'),
        *pair('back', (0, 4, 15), (4, 9, 16), 'frame', drop='up down'),
    ]


def item():
    """The open item with a glazed column, and the tray behind the glass."""
    keep = [b for b in open_lift.ITEM if b.name.split('_')[0] not in ('track', 'board', 'tray')]
    return [*keep, box('column', (4, 7, 4), (12, 11, 12), 'mini_glass', drop='up down')]


COLUMN = {
    'closed/bottom': [*cabinet_base(), *channel(13, 16, 'up')],
    'closed/middle_window': middle('shell_glass', 'glass_in'),
    'closed/middle': middle('shell_wall', 'shell_in'),
    'closed/middle_window_hood': middle('shell_glass', 'glass_in', True),
    'closed/middle_hood': middle('shell_wall', 'shell_in', True),
    'closed/top': head(),
    'closed/top_hood': open_lift.COLUMN['open/top_port'],
    'closed/top_hood_walls': hood_walls(),
}
ITEM = item()
