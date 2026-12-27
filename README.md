# NIC (NECRONISCOOL)

**[Download the latest NIC JAR](https://github.com/kennydnbdbf/NIC/releases/latest/download/NIC.jar)** · Minecraft 26.3 · Fabric

NIC is a client-side Fabric mod for Minecraft 26.3. I use it for Ravengard and to play 40-line sprint from tetris.

Type **`/nic`** to open the menu. Search is in the top right corner (**Ctrl + F**). The picture in the middle shows what your settings look like in game; click something in it to jump to its setting. Every drawing can be turned off on the **Graphics** page. You can bind a key to open the menu under **Keys**.

## Getting started

You'll need Java 25+, Fabric Loader 0.20.1+, and Fabric API 0.167.0+ for Minecraft 26.3. Drop the downloaded NIC JAR into your instance's `mods` folder. If you have an older copy of NIC or Snowrain Plus, remove it first. They share the same mod ID.

For Ravengard, install [Ravengard Plus](https://modrinth.com/mod/ravengardplus) too. NIC uses it to tell when you're in a match and how much an item is worth. If the loot toggles won't turn on, check that it's installed in the same instance.

## Ravengard

- **Smart Loot** takes one stack per click. If you bind it to left-click, use Ctrl + left-click for a normal click.
- **Auto Loot** keeps going until it runs out of eligible items. Hold Ctrl to pause it. Turning either mode on switches the other off.
- **Player gear** shows what other players wear above their heads, also through walls. The icon next to the health bar is their class. The bar is grey, green, blue or purple, whichever rarity most of their gear has. Helmets are cosmetic and don't count.
- **Full blue nearby** warns you when an enemy close by wears a chestplate, leggings and boots that are all rare or better.
- **Material finder** shows which items salvage into the crafting materials you pick. **Ask party** sends the request to party chat, and so does `/needmat 5 Steel Ingot`. Anyone in the party with NIC sees how many they have.
- **NIC salvage menu** replaces the server's salvaging screen. Salvaging takes two clicks, and **Normal view** brings the server's screen back. You can turn it off on the **Salvage** page.

## Kuudra

**Death Tracker** counts starts, restarts, and failed runs. Use `/kdeaths` to see the session report yourself. If you want the party to be able to ask for it, turn on **Party !deathcount**. Anyone in party chat can then type `!deathcount` to get a reply. Run `/kdeaths reset` to clear the session.

For **Waypoints**, look at a block and type `/nkw add Supply drop`, or use `/nkw here Supply drop` to mark the block under your feet. Run `/nkw list` to find its ID, then use `/nkw edit 1` or `/nkw delete 1` for waypoint 1. You can check your markers outside Kuudra with `/nkw preview`.

## A few shortcuts

- `/nic hud` opens the layout editor. Drag widgets where you want them or turn on grid snapping.
- `/snow` opens the same menu as `/nic`. The old name stuck around in the config file too. Your settings are in `config/snowrainplus.properties`.
- `/tetris` starts Snowtris. Clear 40 lines as fast as you can. Use the arrow keys to move, Z and X to rotate, Space to drop, and C to hold. You can tune movement and volume under **Snowtris**.

## About this repo

This is the source for NIC 4.5.0. GitHub's **Download ZIP** gives you the code, so putting that ZIP in `mods` won't work.

Start with [Client.java](src/Client.java) for registration and [Menu.java](src/Menu.java) for settings. The [Fabric manifest](snow/fabric.mod.json) lists the dependencies. [targethealth](targethealth) is the source of what NIC adds inside its bundled Target Health mod: maps, boss markers, mob ESP, player gear, the combat helpers and more. The build gets KastSize, the original Target Health classes, and two binary-only mixins from the pinned 4.3.4 release. Keep that release available. RavenUtils signatures under ci/compile-only are for compilation only.

## Builds

Every successful branch push or pull request has a JAR in [Actions](https://github.com/kennydnbdbf/NIC/actions/workflows/build.yml). Each successful main build also publishes a separate [release](https://github.com/kennydnbdbf/NIC/releases), even if the version hasn't changed. Use the download link at the top for the newest one.

To build locally, put JDK 25 and Python 3.10+ on your PATH and run `python ci/build.py` from the repo root. It checks dependency hashes against `ci/deps.json` and writes the JAR to `dist/`.
