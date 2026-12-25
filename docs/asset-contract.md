# Asset & Model Contract — Create: Conveyor Lift

This file documents the exact resource paths, blockstate properties, and partial-model pivots expected by the Phase 2 & Phase 3 implementation so Phase 1 artwork can replace the placeholders cleanly without merge conflicts.

## Textures Policy (Placeholders)
- Phase 2/3 **does not create any PNG files** under `common/src/main/resources/assets/create_conveyor_lift/textures/`.
- Placeholder JSON models reference built-in Create and Minecraft textures (`create:block/industrial_iron_block`, `create:block/andesite_casing`, `create:block/brass_casing`, `create:block/chute`, `create:block/funnel_open`, `create:block/belt`, `minecraft:block/glass`).
- Phase 1 can add custom PNG textures under `assets/create_conveyor_lift/textures/block/` and update the model JSONs below with zero binary conflicts.

## Blockstate Contract (`assets/create_conveyor_lift/blockstates/conveyor_lift.json`)

Properties on `create_conveyor_lift:conveyor_lift`:
- `part`: `bottom` | `middle` | `top`
- `facing`: `north` | `east` | `south` | `west` (`north` = model default, `east` = `y: 90`, `south` = `y: 180`, `west` = `y: 270`)
- `window`: `true` | `false` (default `true` = exposed window; only visually alters `part=middle`)
- `casing`: `none` | `andesite` | `brass`

### Required Block Models (`assets/create_conveyor_lift/models/block/conveyor_lift/`)
| State | Model Path |
|---|---|
| `part=bottom, casing=none` | `block/conveyor_lift/bottom` |
| `part=bottom, casing=andesite` | `block/conveyor_lift/bottom_andesite` |
| `part=bottom, casing=brass` | `block/conveyor_lift/bottom_brass` |
| `part=middle, window=true, casing=none` | `block/conveyor_lift/middle_window` |
| `part=middle, window=true, casing=andesite` | `block/conveyor_lift/middle_window_andesite` |
| `part=middle, window=true, casing=brass` | `block/conveyor_lift/middle_window_brass` |
| `part=middle, window=false, casing=none` | `block/conveyor_lift/middle_closed` |
| `part=middle, window=false, casing=andesite` | `block/conveyor_lift/middle_closed_andesite` |
| `part=middle, window=false, casing=brass` | `block/conveyor_lift/middle_closed_brass` |
| `part=top, casing=none` | `block/conveyor_lift/top` |
| `part=top, casing=andesite` | `block/conveyor_lift/top_andesite` |
| `part=top, casing=brass` | `block/conveyor_lift/top_brass` |

## Item Model
- `assets/create_conveyor_lift/models/item/conveyor_lift.json`

## Partial Model Contract (Flywheel & BER)
- **Animated folding shelf**: `create_conveyor_lift:block/conveyor_lift/shelf`
  - Authored facing `NORTH` (mouth/front toward `-Z`, rear drive rail toward `+Z`).
  - Hinge pivot is at block coordinates `(8, 8, 12)` (`(0.5, 0.5, 0.75)` in normalized block space).
  - Horizontal tray spans approximately `x: [3, 13]`, `y: [7, 8.5]`, `z: [3, 12]` when deployed (`0°` pitch).
  - Renderer rotates around block center `(0.5, 0.5, 0.5)` by Y to match `facing`, translates vertically along the shaft, and pitches around the hinge `(0.5, 0.5, 0.75)` (`-90°` folded at bottom entry → `0°` flat in shaft → `+90°` folded at top exit).
- **Pulley shafts**: rendered using Create's `AllPartialModels.SHAFT` along the horizontal axis perpendicular to `facing` on `part=bottom` and `part=top` (do not duplicate shaft geometry in static block models).
