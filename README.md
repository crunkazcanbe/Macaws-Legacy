# Macaw's Legacy (Unofficial 1.12.2 port) — PREVIEW

All four MIT **Macaw's** mods by **sketchmacaw**, with their full 1.20 content, in one Minecraft 1.12.2 (Forge / Cleanroom) jar. This is an unofficial port and is not affiliated with sketchmacaw, so please report port bugs here (not to Macaw's issue tracker).

> **PREVIEW / beta.** It was play-tested in single player, but there will be bugs.
> Please **[report them here](../../issues/new?template=bug_report.md)**!

![ALL MACAW MIT](docs/images/all_macaw_mit.png)

## Features
| Family | Blocks | Behaviour (from the upstream code) |
|---|---|---|
| Doors | 245 (+12 prints) | barn/glass/stable/stable-head/japanese/japanese2/bark-glass/beach/classic/cottage/four-panel/modern/mystic/nether/paper/swamp/tropical/waffle/western/whispering... in 11 woods; metal doors (redstone only), jail door, garage doors + portcullises that roll down to the floor |
| Trapdoors | 179 (+12 prints) | 16 styles x 11 woods + metal (redstone only) |
| Fences & Walls | 180 | picket/stockade/horse/highley/pyramid/wired fences + gates, hedges, curved/double gates, wrought-iron fences (stack up: top/middle/bottom parts), modern/railing/pillar/grass-topped walls, cheval de frise (wired ones hurt) |
| Paths & Pavings | 315 | 1-pixel pavings, plank paths, paving blocks you engrave with a pickaxe, path blocks you flatten with a shovel, stairs, slabs |

- Recipes: Macaw's own (prints + crafting); stone ones go through **Future MC's stonecutter** (256 recipes) when Future MC is installed.
- 1.13+ materials (cherry, mangrove, bamboo, crimson, warped, deepslate, blackstone, mud, azalea) exist as blocks; they are
  craftable when a mod provides the material (Future MC, BoP, UBM, Deeper Depths, Depths Update, Retro Future MC, Quark...).
- Replaces the old 1.12 Macaw's Doors 1.0.3 / Fences 1.0.0 / Paths 1.0.2 / Trapdoors 1.0.4: remove those jars and old
  worlds remap onto this mod (same block names).

## Screenshots
![doors1](docs/images/doors1.png)

## Requirements
- Minecraft **1.12.2** with **Forge 14.23.5.2860+** or **[Cleanroom](https://github.com/CleanroomMC/Cleanroom)**
- Nothing. Optional: Future MC (stonecutter recipes, 1.13+ materials); BoP, Quark and others add more craftable materials.

## Download
Get the jar from **[Releases](../../releases)**.

## Please report bugs!
**[Open an issue](../../issues/new?template=bug_report.md)** with `logs/latest.log`, any crash report and your mod list.

## Credits & licenses
- **Macaw's Doors, Trapdoors, Fences and Walls, Paths and Pavings** by sketchmacaw (Kikoz / Kaupenjoe), MIT (code and art), see `LICENSE` and `NOTICE.md`.
- 1.13+ vanilla materials are not shipped as textures. They tint the nearest 1.12 texture at runtime, so no Mojang art is copied.
- This is an unofficial port/add-on, not made or endorsed by the original authors.
- Made with AI (Claude Opus 5.5), directed by Josie. Built with Claude Code and Blockbench.
