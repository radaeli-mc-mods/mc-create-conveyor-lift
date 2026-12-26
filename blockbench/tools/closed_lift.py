"""Enclosed lift: the open lift with a glazed or boarded shell around its column and a full head.

The base, the column, the trays and the turn at the top are the ones in open_lift.py. The shell is one
pixel narrower than the cabinets on both sides, so the column still reads as a shaft between them.
"""
from __future__ import annotations

import open_lift
from lift_kit import Style, box, pair
from open_lift import ATTIC, attic, bearing, bevel, boards, cabinet_base, channel, head_cap, mouth, opening, p_shade, rail, wear

GLINT = (('andesite', 8), ('andesite', 6))      # the only mark on the glass


# ------------------------------------------------------------------------------------- painters
def shell(t, m, joint):
    """Stiles that run on through the blocks. Only a joint with another casing, or between glass and wall, has a rail."""
    f, n = m['skin_frame'], 2 if t.w > 10 else 1
    for y in range(t.h):
        if n == 1:
            t.put(0, y, f, 7 + min(0, wear(y)))
            t.put(t.w - 1, y, f, 2 + (wear(y, 2) > 0))
            continue
        for x, step in ((0, 2 + (wear(y, 1) > 0)), (1, 8 + min(0, wear(y))), (t.w - 2, 5 + min(0, wear(y, 2))), (t.w - 1, 1)):
            t.put(x, y, f, step)
    if joint:
        rail(t, f, t.h - 2, n, t.w - n)
    return n


def p_shell_wall(t, m, joint=False):
    n = 2 if t.w > 10 else 1
    boards(t, m['skin'], n, 0, t.w - n, t.h, rim='ew')
    shell(t, m, joint)


def p_shell_wall_joint(t, m):
    p_shell_wall(t, m, True)


def p_shell_glass(t, m, joint=False):
    """Open frame with a short glint near its upper left corner."""
    n = shell(t, m, joint)
    for x, y, k in ((2, 4, 0), (3, 3, 0), (4, 2, 0), (3, 5, 1), (4, 4, 1), (5, 3, 1)):
        if n + x < t.w - n:
            t.put(n + x - 1, y, *GLINT[k])


def p_shell_glass_joint(t, m):
    p_shell_glass(t, m, True)


def p_shell_in(t, m):
    """Dark lining without a mark between blocks."""
    t.fill('iron', lambda x, y: 1 if x in (0, t.w - 1) else 0)


def p_glass_in(t, m, joint=False):
    n = 2 if t.w > 10 else 1
    p_shade(t, m)
    t.px[:t.h - 2 * joint, n:t.w - n] = 0


def p_glass_in_joint(t, m):
    p_glass_in(t, m, True)


def slot(t, joint):
    """Columns and lower end of the slot in the cover."""
    return 4, t.w - 4, t.h - 4 if joint else t.h


def p_shell_slot(t, m, joint=False):
    """Cover of the return run, with the slot that shows the trays coming back. It ends above a joint."""
    p_shell_wall(t, m, joint)
    f, (x0, x1, y1) = m['skin_frame'], slot(t, joint)
    for y in range(y1):
        t.put(x0 - 1, y, f, 1)
        t.put(x1, y, f, 7 + min(0, wear(y)))
    if joint:
        for x in range(x0 - 1, x1 + 1):
            t.put(x, y1, f, 7 + min(0, wear(x)))
    t.px[:y1, x0:x1] = 0


def p_shell_slot_joint(t, m):
    p_shell_slot(t, m, True)


def p_slot_in(t, m, joint=False):
    p_shell_in(t, m)
    x0, x1, y1 = slot(t, joint)
    t.px[:y1, x0:x1] = 0


def p_slot_in_joint(t, m):
    p_slot_in(t, m, True)


def head_wall(t, m):
    """Wall of the full head: boards laid across down to a rail at the mouth sill, boards below it."""
    f = m['frame']
    bevel(t, f, 0, 0, t.w, t.h)
    attic(t, m)
    boards(t, m['panel'], 2, ATTIC + 2, t.w - 2, 16, across=True)
    boards(t, m['panel'], 2, 18, t.w - 2, t.h - 2)
    rail(t, f, 16, 1, t.w - 1)


def p_full_wall(t, m):
    head_wall(t, m)


def p_full_side(t, m):
    head_wall(t, m)
    opening(t, m, 18, 29)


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
def middle(window, end=''):
    """end: as in the open lift. Right above the base its cabinet takes 4 px of the sides and its mouth 7 of the front."""
    front, wall = (7, 4) if end == 'hood' else (0, 0)
    joint = '_joint' if end == 'joint' else ''
    face, back = ('shell_glass' + joint, 'glass_in' + joint) if window else ('shell_wall' + joint, 'shell_in')
    top = {} if window else {'up': 'shade'}       # seen through the glass above a wall
    return [
        *open_lift.middle(end),
        box('front', (1, front, 0), (15, 16, 1), 'shell_edge', drop='' if end == 'hood' else 'down', **{'up': None, **top}, north=face, south=back),
        *pair('cabin', (1, wall, 1), (2, 16, 9), None, west=face, east=back, **top),
        box('duct', (1, wall, 15), (15, 16, 16), 'shell_edge', drop='up down', south='shell_slot' + joint, north='slot_in' + joint),
    ]


def p_shell_edge(t, m):
    """The pixel the front and the back of the shell stand out over its sides."""
    t.fill(m['skin_frame'], lambda x, y: (4 if x else 6) + min(0, wear(y)))


STYLE.paint['shell_edge'] = p_shell_edge


def head():
    """Closed cap over the whole top block. It turns with the mouth; the channels inside follow the base."""
    return [
        box('front', (0, 0, 0), (16, 13, 1), 'frame', north='full_front', south='inner', down='shade'),
        *pair('side', (0, 0, 1), (1, 31, 15), None, west='full_side', east='inner', down='shade'),
        *bearing(2),
        box('rear', (0, 0, 15), (16, 31, 16), 'frame', drop='up', south='full_wall', north='inner', down='shade'),
        *mouth(),
        *head_cap(),
    ]


def hood_walls(turned):
    """
    Two blocks of height: closes the 5 px between both cabinets. The lugs of the head cover two of the four
    sides. They leave the corners, or both flanks when the top mouth is turned sideways.
    """
    if turned:
        return [*pair('flank', (0, 4, 1), (1, 9, 16), 'frame', drop='up', west='shell_wall', east='inner', down='shade')]
    return [
        *pair('post', (0, 4, 1), (1, 9, 2), 'frame', drop='up down south'),
        *pair('corner', (0, 4, 14), (1, 9, 15), 'frame', drop='up down north south'),
        *pair('back', (0, 4, 15), (4, 9, 16), 'frame', drop='up down'),
    ]


def item():
    """The open item with a glazed column, and the tray behind the glass."""
    keep = [b for b in open_lift.ITEM if b.name.split('_')[0] not in ('track', 'board', 'tray')]
    return [*keep, box('column', (4, 7, 4), (12, 11, 12), 'mini_glass', drop='up down')]


COLUMN = {
    'closed/bottom': [*cabinet_base(), *channel(13, 16, 'up')],
    **{'closed/middle' + glass + ('_' + end if end else ''): middle(bool(glass), end)
       for glass in ('_window', '') for end in ('', 'hood', 'joint')},
    'closed/top': head(),
    'closed/top_hood': open_lift.COLUMN['open/top_port'],
    'closed/top_hood_walls': hood_walls(False),
    'closed/top_hood_flanks': hood_walls(True),
}
ITEM = item()
