# Visual Spec — Create: Conveyor Lift

Measurements and motion shared by the models, the block shapes and the renderers. Resource names are in [asset-contract.md](asset-contract.md). Units are pixels (1/16 block), with the lift facing north and the mouth toward `-Z`.

## Rebuild and review

```powershell
python blockbench/tools/build_conveyor_lift.py --scenes
python blockbench/tools/check_models.py
node ../mc-model-preview/cli.mjs studio docs/model-preview/manifest.json docs/model-preview/conveyor-lift.html
```

The script owns the models, the textures, the blockstates and the `.bbmodel` files, and overwrites them. The scenes read Create from the Gradle cache and are written to `build/`. The generated HTML embeds Create textures for comparison, so treat it as a review file.

## Reference

The layout follows the [Conveyor Lift from Satisfactory](https://satisfactory.wiki.gg/wiki/Conveyor_Lifts): two fixed rails at the back, trays cantilevered toward the front, an open column and heads that turn on their own.

## Open lift

A boarded column between two closed cabinets. `blockbench/tools/open_lift.py` holds its ramps, painters and geometry. Every cube sits on whole pixels.

| Part | Height in its block (px) | Notes |
|---|---|---|
| Base cabinet | 0 to 20 | Reaches 4 px into the segment above. The highest point of a tray turning below is 18.5 |
| Column | 0 to 16 | Industrial iron channels with a wooden board between the carrying run and the return |
| Head cabinet | 9 to 25 | Trays start to fold at 12.5 and reach 23.4. Turns with the top mouth |

- The cabinets and the curtains hide the trays while they turn. A tray only shows while it rises or comes back along the column, and from below, through the opening it rises through.
- Without a casing, the lift is andesite and wood. Andesite Casing covers the channels in wood, and Brass Casing changes the trim to brass and the wood to a darker one.

## Enclosed lift

The open lift with a shell around its column. `blockbench/tools/closed_lift.py` holds only what the open lift does not have. The base cabinet, the channels, the board, the mouths, the trays and the materials are the same.

| Part | Size (px) | Notes |
|---|---|---|
| Shell | 14 wide, 16 deep | One pixel in from the cabinets on both sides, so the column still reads as a shaft between them |
| Head | 0 to 25 | A cabinet as tall as its block, with boards laid across above a rail and upright ones below it |
| Head at two blocks | 4 to 25 | The head of the open lift, with walls that close the 5 px down to the base |

- A segment with a window has clear glass in front and on both sides of the carrying run, with one short glint. The wrench trades it for walls: iron plate without a casing, boards with one.
- The channels show on the sides of the return run. The cover behind them has a slot in every segment, where the trays come back.

## Shading

The painters follow the way Create shades its casings. Light comes from the upper left. Both lifts share them, in `blockbench/tools/open_lift.py`.

| Surface | Shading |
|---|---|
| Frame | Dark arris outside, two or three steps below a lip that catches the light. The lip loses light toward its far end and is darker on the right and at the bottom |
| Boards | A one pixel shadow along the frame, the next pixel still darker, and the light in the middle. Each board has a lit edge, a darker one and a tone that changes along the grain |
| Iron | A shadow along the frame, a lit edge inside it and ragged bands of light. The channels are rounded, from a bright lip into shadow |
| Curtain | Each flap is rounded across. It is dark under the lintel and has a lit fold near its tip |

- Wear and grain are fixed patterns in `WEAR`, `GRAIN`, `BANDS` and `GLOW`. Nothing is random, so building again gives the same textures.
- Every tone comes from a ramp. No pixels are copied from Create.

## Trays

The tray is an industrial iron plate, 8 by 8 px, with a rubber mat in the tones of a Belt on top. The mat is 6 by 6 px and stands 0.5 px above the plate. A full pixel would make the plate touch the board on the way down.

## Tray circuit

`ConveyorLiftCircuit` is the only source of the path. The server, both renderers and `check_models.py` read it.

| Stretch | Tray |
|---|---|
| Front of the tracks, `z` 10.5 | Flat, carrying |
| Over the top | Folds while it rolls to the back |
| Behind the tracks, `z` 13.5 | Folded, parallel to the track |
| Under the bottom | Opens while it rolls to the front |

- A lift has two trays per block of height. None is created or removed.
- Down is the same path in reverse.
- Trays in front are exactly one block apart, like items on a full Belt. Over the ends and behind the tracks they move a little slower, because that part of the circuit is shorter than its trays would need.
- At the bottom a tray opens late, over 10.25 px. Opening sooner would cut through the cargo of the tray ahead.
- When the exit is blocked, the whole circuit stops with its cargo.

### Meeting the Belt

An item only rises on a tray, so a tray has to be at the entry when the item gets there. The lift looks at the Belt in front of its entry and changes the speed of the whole circuit by up to 35%, so that the next tray arrives together with the next item.

- The speed goes back to normal when nothing is coming.
- On average, a lift never carries more than its RPM allows. A Belt faster than the lift still queues at the entry.
- Only a Belt is read ahead. Cargo from Funnels, Mechanical Arms or Depots waits for the next tray, one block of travel at most.

### What the player sees

The trays set the pace of the cargo, so what the player sees is where the item is. An enclosed lift runs the same circuit and shows it through the glass and the slots of the rear cover.

## Cargo

| Point | Value |
|---|---|
| Surface at both mouths, same as a Belt | 13 |
| Tray hinge at a mouth | 12.5 |
| Tray surface above its hinge | 0.5 |
| Cargo depth on a tray | 6.5 |

Cargo rests on the tray surface, drawn with the same offset Create uses for Belts and Depots. It slides between the mouth and the tray in the first and last 2 px of travel.

## Curtain

- Each port has four flaps. They use Create's own flap curve and the funnel sound.
- An item going in pushes them inward. An item coming out pushes them outward.
- While cargo stands in the mouth, the flaps rest on it.
- The flaps are 10 px long and reach the Belt, so no gap shows the tray behind them.

`LiftCurtain` holds the state. The server only sends a counter of pushes, and each client animates the swing.

## Clearance

The mouth of a port is as tall as a Belt tunnel, so the top head reaches about 9 px into the block above. The outline and the collision follow the cabinets, including the 4 px of the base and the 9 px of the head that reach into the block above. The shell of an enclosed lift is solid.

`check_models.py` moves the trays around the whole circuit and carries cargo through it. It fails if a tray or a package touches a wall, or if two faces share a plane.

## Shafts

Use `shaft_stub` on both bearings of each port instead of a full shaft, which would cross the space where trays turn and cargo rises.

## Rendering

- Glass and flaps use `minecraft:cutout`. The models declare it for NeoForge and Forge. Fabric registers the layer in code for both blocks.
- Tall lifts report every section they cross to Flywheel, so lighting stays correct along the column.

## Placement preview

After the first click, `ConveyorLiftGhost` draws the ends of the lift through the ghost blocks of Create's rendering library. It takes the states from `segmentState` and the poses from `ConveyorLiftPoses`, so the preview has the size, the trays, the flaps and the shafts of the placed lift.

- Only the ends are drawn.
- Particles run between the ends, with the colors and the density Create uses for Belts. They turn red together with the ends when the lift cannot be placed.
- Scrolling turns the second end by 90°. While there is no second end above or below the first one, it turns the first end if the player looks at it. Anywhere else, the scroll changes the selected slot as usual.
- An end the player has turned keeps its facing, also next to a Belt or a Funnel, until the lift is placed or cancelled.
