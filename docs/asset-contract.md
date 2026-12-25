# Asset & Model Contract — Create: Conveyor Lift

Resource paths, blockstate properties and partial models shared by the models and the code of the three loaders. Measurements and motion are in [visual-spec.md](visual-spec.md).

`blockbench/tools/build_conveyor_lift.py` generates every model, texture and blockstate listed here. Change the script, not the JSON.

## Blocks

| Block | Shape | Wrench on a middle |
|---|---|---|
| `create_conveyor_lift:conveyor_lift` | Open tracks. Default lift. | Nothing |
| `create_conveyor_lift:enclosed_conveyor_lift` | Cabin in front, duct behind | Switches that segment between glass and wall |

Both share the block entity, the logic and the moving parts.

## Properties

| Property | Values | Block | Meaning |
|---|---|---|---|
| `part` | `bottom`, `middle`, `top` | both | Segment |
| `facing` | horizontal | both | Mouth of a port. Middles follow the bottom |
| `track` | horizontal | both | Side the trays travel on: the `facing` of the bottom, on every segment |
| `casing` | `none`, `andesite`, `brass` | both | Texture set |
| `window` | `true`, `false` | enclosed | Glass (default) or wall. Only changes `middle` |
| `hood` | `true`, `false` | enclosed | `true` on the segment right above the bottom, whose front has to clear the hood of the bottom mouth |

`north` is the model default. `east`, `south` and `west` rotate by `y` 90, 180 and 270.

## Block models

Under `assets/create_conveyor_lift/models/block/conveyor_lift/`. Each has an `_andesite` and a `_brass` variant.

| State | Model | Rotated by |
|---|---|---|
| Open, `bottom` | `open/bottom` | `facing` |
| Open, `middle` | `open/middle` | `facing` |
| Open, `top` | `open/top_track` and `open/top_port` | `track` and `facing` |
| Enclosed, `bottom` | `closed/bottom` | `facing` |
| Enclosed, `middle` | `closed/middle`, `closed/middle_window` | `facing` |
| Enclosed, `middle`, `hood=true` | `closed/middle_hood`, `closed/middle_window_hood` | `facing` |
| Enclosed, `top` | `closed/top` | `facing` |
| Enclosed, `top`, `hood=true` | `closed/top_hood` and `closed/top_hood_walls` | `facing` and `track` |

Item models: `models/item/conveyor_lift` and `models/item/enclosed_conveyor_lift`.

## Partial models

Rendered by Flywheel, or by the block entity renderer when Flywheel is off. They face north.

| Model | Use | Pivot (px) |
|---|---|---|
| `shelf` | One tray, lying flat | `(8, 8, 10.5)` |
| `flap` | First of the four curtain flaps. The others are 3 px apart in `+X` | `(8, 23, -0.75)` |
| `shaft_stub` | Both bearings of each port. Points south, like Create's `SHAFT_HALF` | Block centre |

Shafts, trays and flaps must not appear in the static block models.
