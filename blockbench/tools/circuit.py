"""Tray path for the review scenes and the checks.

The measurements are read from ConveyorLiftCircuit.java, so models are always checked against the
path the game uses. All values here are pixels.
"""
from __future__ import annotations

import math
import re
from pathlib import Path

SOURCE = Path(__file__).resolve().parents[2] / 'common/src/main/java/com/radaeli/createconveyorlift/ConveyorLiftCircuit.java'
_values = {k: float(v) for k, v in re.findall(
    r'(\w+) = (-?[\d.]+)f \* PX;', SOURCE.read_text(encoding='utf-8'))}
FRONT_Z, BACK_Z, PORT_HINGE, SURFACE, BOTTOM_RUN, TOP_RUN, BOTTOM_SWING, CARGO_Z, SLIDE, FLAP_Y, FLAP_Z, FLAP_STEP = (
    _values[k] for k in ('FRONT_Z', 'BACK_Z', 'PORT_HINGE', 'SURFACE', 'BOTTOM_RUN', 'TOP_RUN', 'BOTTOM_SWING', 'CARGO_Z',
                         'SLIDE', 'FLAP_Y', 'FLAP_Z', 'FLAP_STEP'))
RADIUS = (BACK_Z - FRONT_Z) / 2
HALF_TURN = math.pi * RADIUS
BOTTOM_FOLD, TOP_FOLD = 2 * BOTTOM_RUN + HALF_TURN, 2 * TOP_RUN + HALF_TURN


def loop_length(height):
    return 32 * (height - 1) + TOP_FOLD + BOTTOM_FOLD


def path(position, height):
    """Distance along the loop for a position on the chain, which is counted in trays.

    Trays are one block apart in front. Behind the tracks they share the rest of the loop evenly.
    """
    travel, trays = height - 1, 2 * height
    position %= trays
    if position <= travel:
        return 16 * position
    return 16 * travel + (position - travel) * (loop_length(height) - 16 * travel) / (trays - travel)


def _turn(d, run):
    if d <= run:
        return d, FRONT_Z
    if d < run + HALF_TURN:
        a = (d - run) / RADIUS
        return run + RADIUS * math.sin(a), FRONT_Z + RADIUS * (1 - math.cos(a))
    return 2 * run + HALF_TURN - d, BACK_Z


def _fold(t):
    t = max(0, min(1, t))
    return 90 * t * t * (3 - 2 * t)


def pose(d, height):
    """Hinge height, hinge depth and tray angle at distance d from the bottom mouth."""
    travel, d = 16 * (height - 1), d % loop_length(height)
    if d <= travel:
        return PORT_HINGE + d, FRONT_Z, 0
    d -= travel
    if d < TOP_FOLD:
        rise, z = _turn(d, TOP_RUN)
        return PORT_HINGE + travel + rise, z, _fold(d / TOP_FOLD)
    d -= TOP_FOLD
    if d <= travel:
        return PORT_HINGE + travel - d, BACK_Z, 90
    d = BOTTOM_FOLD - (d - travel)
    rise, z = _turn(d, BOTTOM_RUN)
    return PORT_HINGE - rise, z, _fold(d / BOTTOM_SWING)


def slide(d, height):
    """1 in a mouth, 0 on the tray, for cargo whose tray is at distance d."""
    t = max(0, min(d, 16 * (height - 1) - d)) / SLIDE
    return 0 if t >= 1 else (1 - t) ** 2
