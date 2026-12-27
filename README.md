<p align="center" style="text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-conveyor-lift/main/docs/gallery/gifs/hero.gif" alt="Two Conveyor Lifts and two Belts carrying gold blocks around a closed loop" width="960"></p>

<p align="center" style="text-align: center;">An addon for <b>Create</b></p>

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-conveyor-lift/main/docs/gallery/section-titles/what_it_is.png" alt="WHAT IT IS?" width="240"></p>

**Mechanical Belts** are great at moving things across a factory. Moving them straight up is another story: you end up with long diagonal Belts or a stack of Chutes and fans.

**Create: Conveyor Lift** adds a vertical Belt that fits in a **single column**. Trays ride up one side and fold back down the other, carrying items and **Packages** between floors. It runs on the same rotation as your Belts, connects to them directly, and turns around when they do.

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-conveyor-lift/main/docs/gallery/section-titles/what_can_it_do.png" alt="WHAT CAN IT DO?" width="240"></p>

### Move cargo up and down

- **Both directions:** Reverse the rotation and the lift goes the other way. The entry becomes the exit. Stop it and the cargo waits on its trays.
- **Speed:** The same as a **Mechanical Belt** at the same RPM, with no stress impact by default.
- **Height:** From `2` to `32` blocks. The whole lift costs **one item**, however tall it is.
- **Two ports:** The bottom and the top each face any of the four sides, on their own. Both have a **Shaft** on either side, so either end can drive the lift, or the next Belt.

### Feed it anywhere

- **Belts and Depots:** Point a Belt at the mouth of the entry port and it hands its cargo over. The other port passes it on to a **Belt** or a **Depot**, or drops it in the open.
- **Funnels and Chutes:** They work on **every block** of the lift, from any side. Load it halfway up or pull items out on any floor.
- **Packages:** They ride standing up and keep their address and contents.
- **By hand:** **Right-Click** the curtain of a port to put items in. Use an empty hand to take them out.

### Open or enclosed

- **Conveyor Lift:** An open column with every tray in sight. Crafted from `4` **Andesite Alloy**, `2` **Mechanical Belts**, `2` **Shafts** and `1` **Chute**.
- **Enclosed Conveyor Lift:** The same lift inside a shell. Use a **Wrench** on any block between the ports to switch it between **glass** and **wall**. Crafted from a **Conveyor Lift** and `2` **Iron Sheets**.

### Match your factory

- **Casings:** **Right-Click** a block of the lift with **Andesite**, **Brass**, **Copper** or **Train Casing**, or with a block of **Industrial** or **Weathered Iron**. Neighbours with the same casing join into one seamless column.
- **Brackets:** Clamp a **Wooden** or **Metal Bracket** to any block between the ports.
- **Changed your mind?** A **Wrench** takes the bracket off first, then the casing, and gives both back.

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-conveyor-lift/main/docs/gallery/section-titles/how-do-i-use-it.png" alt="HOW DO I USE IT?" width="440"></p>

1. **Set the first port:** **Right-Click** where the lift should start. Next to a Belt, Funnel, Depot, Chute or chest, the port turns to face it.
2. **Set the second port:** Aim at a block face right above or below the first port. A preview shows both ends, with **green** particles if the lift fits and **red** ones if it does not.
3. **Turn the ports:** **Scroll** before you click to rotate the port you are placing. Then **Right-Click** to build the lift. **Sneak + Right-Click** cancels.
4. **Give it rotation:** Connect a **Shaft** to the side of either port. To go the other way, reverse the rotation.
5. **Adjust it later:** **Right-Click** a port with a **Wrench** to turn it, once its casing is off. **Sneak + Right-Click** any part with a **Wrench** to pick up the whole lift, with its cargo, casings and brackets.

Wear **Engineer's Goggles** to see the direction, the height and how many items are on the way.

> **Heads up:** the top port is taller than one block, so leave **one free block** above it.

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-conveyor-lift/main/docs/gallery/section-titles/can_i_config.png" alt="CAN I CONFIGURE IT?" width="440"></p>

Yes, on the server side, in `create_conveyor_lift-server.toml`. It is in the `config` folder on **NeoForge** and **Fabric**, and in the `serverconfig` folder of the world on **Forge**.

| Option | Side | Default | What it does |
| :--- | :--- | :--- | :--- |
| `maxHeight` | Server | `32` | Tallest lift you can place, from `2` to `128` blocks |
| `stressImpact` | Server | `0.0` | Stress impact of the lift per RPM, from `0.0` to `16.0`. `0.0` matches a Mechanical Belt |

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-conveyor-lift/main/docs/gallery/section-titles/requirements.png" alt="REQUIREMENTS" width="340"></p>

| Minecraft | Mod loader | Required |
| :--- | :--- | :--- |
| `1.21.1` | NeoForge `21.1.236+` | **Create** `6.0.10+` (`<6.1.0`) |
| `1.20.1` | Forge `47.4.0+` | **Create** `6.0.8` |
| `1.20.1` | Fabric Loader `0.17.2+` | **Create Fabric** `6.0.8.1+` and **Fabric API** `0.92.6+` |

- **Environment:** Required on both **client and server**.

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-conveyor-lift/main/docs/gallery/section-titles/found_a_bug.png" alt="FOUND A BUG?" width="240"></p>

Open an issue on [GitHub Issues](https://github.com/radaeli-mc-mods/mc-create-conveyor-lift/issues) and include:

- Your **Minecraft**, **mod loader**, **Create** and **Conveyor Lift** versions
- What feeds the lift, what takes its cargo and which end gets the rotation. A screenshot helps a lot
- Your `latest.log` if the game crashed

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-conveyor-lift/main/docs/gallery/section-titles/can_i_use.png" alt="CAN I USE THIS IN A MODPACK?" width="440"></p>

Yes. **Create: Conveyor Lift** is licensed under **MIT**, so feel free to include it in any modpack, public or private.

---

*Made by Radaeli. See what changed in the [changelog](https://github.com/radaeli-mc-mods/mc-create-conveyor-lift/blob/main/CHANGELOG.md).*
