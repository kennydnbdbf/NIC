# NIC (NECRONISCOOL)

NIC is a client-side Fabric mod for Minecraft 26.3. I use it mostly for Ravengard, but there's also a Kuudra tracker, a HUD editor, and a 40-line sprint game for when the party says "one minute."

Type **`/nic`** to open the menu. If you know what a setting does but can't remember where I put it, press **Ctrl + F**. You can bind a key to open the menu under **Controls**.

## Getting started

You'll need Java 25+, Fabric Loader 0.19.5+, and Fabric API 0.167.0+ for Minecraft 26.3. Drop the NIC 4.3.4 JAR into your instance's `mods` folder. If you have an older copy of NIC or Snowrain Plus, remove it first. They share the same mod ID.

For Ravengard, install [Ravengard Plus](https://modrinth.com/mod/ravengardplus) too. NIC uses it to tell when you're in a match and how much an item is worth. If the loot toggles won't turn on, check that it's installed in the same instance.

## Ravengard

The two tabs that are easy to mix up are **Loot** and **Chests**. Pick how you want to loot under **Loot**, then set your price and rarity filters under **Chests**.

- **Smart Loot** takes one stack per click. If you bind it to left-click, use Ctrl + left-click for a normal click.
- **Auto Loot** keeps going until it runs out of eligible items. Hold Ctrl to pause it. Turning either mode on switches the other off.

For example, if you want everything worth at least 10 crowns plus every rare item, set **Minimum crowns** to 10 and **Rarity override** to Rare. The price is per item. Crafting materials have their own settings under **Loot**.

You can change highlight colors and ranges under **ESP**, set health and pickup warnings under **Alerts**, and adjust the roster with `/ravenhud`. The wand, healing, and shield settings are under **Combat**. Check your server's rules before using automation or highlights.

## Kuudra

**Death Tracker** counts starts, restarts, and failed runs. Use `/kdeaths` to see the session report yourself. If you want the party to be able to ask for it, turn on **Party !deathcount**. Anyone in party chat can then type `!deathcount` to get a reply. Run `/kdeaths reset` to clear the session.

For **Waypoints**, look at a block and type `/nkw add Supply drop`, or use `/nkw here Supply drop` to mark the block under your feet. Run `/nkw list` to find its ID, then use `/nkw edit 1` or `/nkw delete 1` for waypoint 1. You can check your markers outside Kuudra with `/nkw preview`.

## A few shortcuts

- `/nic hud` opens the layout editor. Drag widgets where you want them or turn on grid snapping.
- `/snow` opens the same menu as `/nic`. The old name stuck around in the config file too. Your settings are in `config/snowrainplus.properties`.
- `/tetris` starts Flux Sprint. Clear 40 lines as fast as you can. Use the arrow keys to move, Z and X to rotate, Space to drop, and C to hold. You can tune movement and volume under **HUD**.

## About this repo

This is the source for NIC 4.3.4. GitHub's **Download ZIP** gives you the code, so putting that ZIP in `mods` won't work.

Start with [Client.java](src/Client.java) for registration and [Menu.java](src/Menu.java) for settings. The [Fabric manifest](snow/fabric.mod.json) lists the dependencies. The packaged mod bundles KastSize and Target Health, but their JARs and the local build setup aren't included here.
