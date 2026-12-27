# NECRONISCOOL (NIC)

Client-side Fabric mod for **Minecraft 26.3**. NIC brings Ravengard tools, Kuudra session tracking, and a customizable HUD into one menu.

**Open `/nic` in-game.** Press **Ctrl + F** to find a setting, or use **`/nic hud`** to move and resize HUD elements.

## Install

1. Use Minecraft **26.3**, Java **25 or newer**, Fabric Loader **0.19.5 or newer**, and Fabric API **0.167.0 or newer** for 26.3.
2. Place the packaged NIC JAR in the instance's `mods` folder. Keep only one active NIC or Snowrain Plus version. Both use the mod ID `snowrainplus`.
3. Install [Ravengard Plus](https://modrinth.com/mod/ravengardplus) for Ravengard detection, crown prices, and loot automation.
4. Launch Minecraft, join a world, and run `/nic`. Set your preferred menu key under **Controls**.

This repository contains source for **NIC 4.3.4**. GitHub's **Download ZIP** gives you the source files. Minecraft needs the packaged JAR.

## Find a feature

| Menu | What you can do |
| --- | --- |
| Ravengard → ESP | Choose which players, corpses, chests, floor items, and portals to highlight. Adjust colors, ranges, and markers. |
| Ravengard → Chests & Loot | Set crown and rarity filters, manage opened containers, and choose Smart Loot or Auto Loot. Only one loot mode can run at a time. |
| Ravengard → Alerts | Set health warnings and rare pickup sounds, titles, and thresholds. |
| Ravengard → Roster, Combat & Map | Customize the player list, wand casting, healing, shield blocking, and map markers. |
| Kuudra → Death Tracker | Review runs, restarts, and failures. Enable party replies for `!deathcount`. |
| Kuudra → Waypoints | Highlight blocks and manage saved positions. |
| HUD & Style | Arrange widgets, show FPS, ping, estimated server TPS, and session time, or change the theme. |
| Controls, Commands & Chat | Bind shortcuts, assign chat messages to keys, and enable right-click copying. |
| KastSize & Zoom | Adjust the aspect ratio and camera zoom. |

Check the server's rules before using highlighting or automated actions.

## Command reference

| Command | Action |
| --- | --- |
| `/nic` or `/snow` | Open settings |
| `/nic hud` | Edit the HUD layout |
| `/ravenhud` | Jump to roster settings |
| `/kdeaths` | Show the current Kuudra session report locally |
| `/kdeaths reset` | Clear the session totals immediately |
| `/nkw list` | List waypoint names, IDs, and coordinates |
| `/nkw add [name]` | Mark the targeted block |
| `/nkw here [name]` | Mark the block under your feet |
| `/nkw edit [id]` or `/nkw delete [id]` | Open the editor or deletion prompt for a waypoint |
| `/nkw preview` | Toggle waypoint previews outside Kuudra |
| `/tetris` | Play the built-in Flux Sprint minigame |

**Example:** Stand on a block you want to remember and run `/nkw here Supply drop`. Use `/nkw list` to find its ID, then `/nkw edit 1` if its ID is 1.

**Party chat:** When **Party !deathcount** is enabled, sending `!deathcount` in Hypixel party chat triggers a party reply. Use `/kdeaths` for a private report.

## Flux Sprint

Clear 40 lines as fast as you can. Open **HUD → Flux handling** for movement timing, soft drop speed, and rotation buffering. Adjust **Flux volume** separately.

| Keys | Action |
| --- | --- |
| Left / Right / Down | Move or soft drop |
| Z / X or Up | Rotate |
| Space | Hard drop |
| C or Left Shift | Hold |
| P / R / M | Pause, restart, or mute |
| Esc | Return |

## Source and configuration

- [src/](src/) contains the client, settings screens, renderers, and game logic.
- [snow/fabric.mod.json](snow/fabric.mod.json) declares the entry point, dependencies, and bundled mods.
- [snow/snowrain.mixins.json](snow/snowrain.mixins.json) lists the mixins.
- [snow/assets/](snow/assets/) contains the sound resources.
- Main preferences live in `config/snowrainplus.properties` inside each Minecraft instance.

The packaged mod includes KastSize and Target Health. This source snapshot excludes their nested JARs, compiled builds, private settings, and logs. A fresh clone needs the matching dependencies and a local build setup to reproduce the packaged mod.
