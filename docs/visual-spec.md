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

A boarded column between two closed cabinets. `blockbench/tools/open_lift.py` holds its ramps, painters and geometry. Every cube sits on whole pixels, except for the recess around a shaft.

| Part | Height in its block (px) | Notes |
|---|---|---|
| Base cabinet | 0 to 20 | Reaches 4 px into the segment above. The highest point of a tray turning below is 18.5 |
| Column | 0 to 16 | Industrial iron channels with a wooden board between the carrying run and the return |
| Head cabinet | 9 to 25 | Trays start to fold at 12.5 and reach 23.4. Turns with the top mouth |

- The cabinets and the curtains hide the trays while they turn. A tray only shows while it rises or comes back along the column, and from below, through the opening it rises through.
- Without a casing, the lift is andesite and wood. A casing covers the channels and changes the trim and the infill of the whole segment:

| Casing | Trim | Infill |
|---|---|---|
| Andesite Casing | Andesite | Wood |
| Brass Casing | Brass | Dark wood |
| Copper Casing | Copper | Dark grey boards |
| Industrial Iron Block | Dark iron with a bright rivet in each corner | Cast iron plates |
| Weathered Iron Block | Brown iron with specks of moss and a bright rivet in each corner | Cast plates in brown, with moss in their shadows |
| Train Casing | Bright gold | Dark polished plate with a slanted sheen |

## Shaft openings

- The side of a cabinet is set back by 0.95 px inside its frame, as in Create's Gearbox. The shaft reaches the edge of the block, so it stands out of the panel.
- The panel shows an eight pixel octagon: an iron rim around a black hole, wide enough for the corners of a turning shaft.
- The opening is 12 by 10 px in the base and 12 by 11 px in the head of an enclosed lift. In the head of an open lift it is 10 by 8 px, and a lug holds its lower half. The lug ends at 4 px, where the base of a lift of two blocks begins.

## Connected column

- The channels, the board, the shell and the glass run on from block to block without a mark. So does the slot at the back.
- A two pixel rail closes the lower edge of a segment if the one below has another casing, or if glass meets a wall.
- The Wrench takes a casing off first and gives it back. Only a bare segment turns its mouth or swaps its window. The window stays as it is under a casing.

## Enclosed lift

The open lift with a shell around its column. `blockbench/tools/closed_lift.py` holds only what the open lift does not have. The base cabinet, the channels, the board, the mouths, the trays and the materials are the same.

| Part | Size (px) | Notes |
|---|---|---|
| Shell | 14 wide, 16 deep | One pixel in from the cabinets on both sides, so the column still reads as a shaft between them |
| Head | 0 to 25 | A cabinet as tall as its block, with boards laid across above a rail and upright ones below it |
| Head at two blocks | 4 to 25 | The head of the open lift, with walls that close the 5 px down to the base |

- A segment with a window has clear glass in front and on both sides of the carrying run, with one short glint. The wrench trades it for walls: iron plate without a casing, the infill of the casing with one.
- The channels show on the sides of the return run. The cover behind them has a slot along the whole column, where the trays come back.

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

The mouth of a port is as tall as a Belt tunnel, so it reaches into the block above. The head fills that block up to its top, so that Chutes, Funnels and other blocks sit flush on it. The outline and the collision follow the cabinets, including the 4 px of the base that reach into the segment above. The shell of an enclosed lift is solid.

- The game only looks for a shape in the block a player aims through, so the head has a block of its own above the lift, `lift_head`. No other block fits in there, and a lift needs that block to be free.
- The second segment carries the shape of the base cabinet and of the mouth that reach into it. A click on them goes to the bottom segment.

## Items by hand

A right click puts items in, or takes them out with an empty hand, only on the curtain of a mouth: 12 px wide, from 13 to 23 px above the floor of its port. Everywhere else the player places blocks as on any other block. A click with a casing or the Wrench works on the whole lift.

## Brackets

A Wooden or Metal Bracket goes on any segment between the ports with a right click. A second one of the other kind takes its place. The Wrench takes the bracket off before the casing. Both come back when the lift is broken.

| Part | Place, for a lift that faces north |
|---|---|
| Plate, one per side | x 0 to 1, y 4 to 14, z 6 to 16. It lies against the block beside the lift |
| Front jaw, open lift | x 1 to 3, z 7 to 9, in front of the channel |
| Back jaw, open lift | x 1 to 4, z 15 to 16, behind the channel |

- The jaws hold the channels from outside. Trays start at x = 4 and the largest cargo at x = 3.5, so nothing crosses their way. `check_models.py` runs the trays and the cargo past them.
- The shell of an enclosed lift already covers the channels, so its bracket is the two plates.
- Nothing starts below 4 px, where the cabinet of the base ends.

## Items by Funnel and Chute

Every block of a lift takes and gives items on any side through Funnels and Chutes, whichever way the lift runs, and also while it stands still.

| Block | Where the item goes |
|---|---|
| Entry port | Into the mouth, onto the next tray |
| Segment between the ports | Onto the tray in front of that segment, if it is free |
| Exit port, head | Into the mouth, out with the next step |

- Direct input, as from a Belt, Depot or another lift, only goes through the mouth of the entry port. The sides, the back and the segments between the ports refuse it, and a Belt that ends there holds its items.
- Items that fall on the head stay on top of it.
- The curtain only swings for items that go through the mouth.
- The head does not suffocate entities, because Packages leave the mouth right below it.

## Lifts of earlier versions

A lift checks its segments when it loads. It turns the tracks to the side of the bottom mouth, sets `hood` and `joint` and adds its `lift_head`. If another block stands above it, that block stays.

`check_models.py` moves the trays around the whole circuit and carries cargo through it. It fails if a tray or a package touches a wall, or if two faces share a plane.

## Shafts

Use `shaft_stub` on both bearings of each port instead of a full shaft, which would cross the space where trays turn and cargo rises.

Both ports turn at the same speed. They turn the same way if their mouths face opposite sides, like the two pulleys of a Belt, and against each other if both face the same side. A Belt driven by the shaft of the exit port always runs away from the lift. Lifts saved with the older rotation are corrected half a second after they load.

## Rendering

- Glass and flaps use `minecraft:cutout`. The models declare it for NeoForge and Forge. Fabric registers the layer in code for both blocks.
- Tall lifts report every section they cross to Flywheel, so lighting stays correct along the column.

## Placement preview

After the first click, `ConveyorLiftGhost` draws the ends of the lift through the ghost blocks of Create's rendering library. It takes the states from `segmentState` and the poses from `ConveyorLiftPoses`, so the preview has the size, the trays, the flaps and the shafts of the placed lift.

- Only the ends are drawn.
- Particles run between the ends, with the colors and the density Create uses for Belts. They turn red together with the ends when the lift cannot be placed.
- Scrolling turns the second end by 90°. While there is no second end above or below the first one, it turns the first end if the player looks at it. Anywhere else, the scroll changes the selected slot as usual.
- An end the player has turned keeps its facing, also next to a Belt or a Funnel, until the lift is placed or cancelled.
