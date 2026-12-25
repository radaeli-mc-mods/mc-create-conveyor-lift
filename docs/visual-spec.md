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

The trays set the pace of the cargo, so what the player sees is where the item is. An enclosed lift runs the same circuit and shows it through the glass and the slots of the rear duct.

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

`LiftCurtain` holds the state. The server only sends a counter of pushes, and each client animates the swing.

## Clearance

The mouth of a port is as tall as a Belt tunnel, so the top head reaches about 9 px into the block above. Outline and collision shapes account for the space inside each block.

`check_models.py` moves the trays around the whole circuit and carries cargo through it. It fails if a tray or a package touches a wall, or if two faces share a plane.

## Shafts

Use `shaft_stub` on both bearings of each port instead of a full shaft, which would cross the space where trays turn and cargo rises.

## Rendering

- Glass and flaps use `minecraft:cutout`. The models declare it for NeoForge and Forge. Fabric registers the layer in code for both blocks.
- Tall lifts report every section they cross to Flywheel, so lighting stays correct along the column.
