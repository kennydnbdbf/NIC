package snowrain.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.targethealth.client.Extras;
import dev.targethealth.client.Killswitch;
import dev.targethealth.client.arena.ArenaAlerts;
import dev.targethealth.client.boss.BossMarkers;
import dev.targethealth.client.combat.AutoBlock;
import dev.targethealth.client.combat.AutoClicker;
import dev.targethealth.client.esp.MobEsp;
import dev.targethealth.client.esp.RareMobs;
import dev.targethealth.client.hud.ClassLevels;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.Player;

/** Puts the added features into NIC's own menu and player list. In NIC's package because those are package-private. */
public final class NicExtras {
    public static final String CHARGE = "Click at charge", TIMER_Y = "Timer height", ADD_DELAY = "Auto-add delay", TRIGGER_AT = "Trigger at charge";
    private static final int KILL_KEY = 101, CLICK_KEY = 102, MAP_KEY = 103; // above NIC's own key slots
    private static final int ESP = 0, ALERTS = 11, LOOT = 10, ROSTER = 15, COMBAT = 16, MAP = 17, BARS = 18, KILL = 19, GRAPHICS = 20, SALVAGE = 23;
    private static final String[] BOSSES = {"Hobgoblin", "Killer Plant", "Goblin Demon", "Goblin Chief", "Priest", "Jailer", "Bookkeeper", "Bandits", "Larry", "Guardian",
            "Iron Core", "Cursed Knight", "Wraith", "Skeletree"};
    private static int boss;
    private static String confirm = ""; // the marker whose Remove was clicked once
    private static String note = "";

    private NicExtras() { }

    // ---- /nic menu ----

    public static void esp(Menu m) {
        m.group(ESP, "Mob ESP", "Mob ESP", "Orange mobs, purple bosses   /mobesp", MobEsp.enabled(),
                click(m, MobEsp::toggle), () -> {
            sw(m, ESP, "Mob outlines", "Normal mobs in orange", "mobOutline");
            sw(m, ESP, "Miniboss outlines", "Bosses in purple", "bossOutline");
        });
    }

    public static void rest(Menu m) {
        m.group(ESP, "Player gear", "Player gear", "What enemies wear, through walls", Extras.playerGear,
                click(m, () -> flip(() -> Extras.playerGear = !Extras.playerGear)), () -> {
            sw(m, ESP, "Gear row", "The items above their head", "gearItems");
            sw(m, ESP, "Class icon", "Next to the health bar", "gearClass");
            sw(m, ESP, "Rarity colored bar", "In the rarity most of their gear has", "gearColor");
        });
        m.group(ESP, "Miniboss markers", "Miniboss markers", "On the map, minimap and in the world   /bossmap", Extras.bossMarkers,
                click(m, () -> flip(() -> Extras.bossMarkers = !Extras.bossMarkers)), () -> {
            sw(m, MAP, "Miniboss icons on maps", "Minimap and big map", "bossMap");
            sw(m, MAP, "Miniboss markers in the world", "The three nearest", "bossWorld");
            markers(m);
        });
boolean lines = Extras.tracerMobs || Extras.tracerPlayers || Extras.tracerChests || Extras.tracerRare;
m.group(ESP, "Tracers", "Tracers", "Lines from your crosshair to what the ESPs show", lines,
        click(m, () -> flip(() -> Extras.tracerMobs = Extras.tracerPlayers = Extras.tracerChests = Extras.tracerRare = !lines)), () -> {
    m.add(ESP, "Mob tracers", "Needs Mob ESP on", Extras.tracerMobs, click(m, () -> flip(() -> Extras.tracerMobs = !Extras.tracerMobs)));
    m.add(ESP, "Player tracers", "Needs player ESP on", Extras.tracerPlayers, click(m, () -> flip(() -> Extras.tracerPlayers = !Extras.tracerPlayers)));
    m.add(ESP, "Chest tracers", "Needs chest ESP on", Extras.tracerChests, click(m, () -> flip(() -> Extras.tracerChests = !Extras.tracerChests)));
    m.add(ESP, "Rare creature tracers", "Needs the rare tracker on", Extras.tracerRare, click(m, () -> flip(() -> Extras.tracerRare = !Extras.tracerRare)));
});
m.group(ALERTS, "Rare creatures", "Rare creatures", "Alert, marker and line for Mini and Silver Mimics", Extras.rareTracker,
        click(m, RareMobs::toggle), () -> {
    sw(m, ALERTS, "Rare creature title", "Big text when one appears", "rareTitle");
    sw(m, ALERTS, "Rare creature marker", "Diamond where it is", "rareMarker");
    m.add(ALERTS, "Rare creature sound", "Plays a sound when one appears", Extras.rareSound, click(m, () -> flip(() -> Extras.rareSound = !Extras.rareSound)));
    m.add(ALERTS, "Test rare alert", "Shows the title, sound and chat line", "Test", RareMobs::test);
});
m.group(MAP, "Map and routes", "Map and routes", "Click a room on the big map for a route", Extras.customMap,
        click(m, () -> flip(() -> Extras.customMap = !Extras.customMap)), () -> {
    key(m, ESP, MAP_KEY, "Map key", "Opens the big map. Right-click avoids a room", Extras.mapKey);
    m.add(ESP, "Turn minimap with you", "Off keeps north at the top", Extras.rotateMinimap, click(m, () -> flip(() -> Extras.rotateMinimap = !Extras.rotateMinimap)));
    m.add(ESP, "Route to miniboss kills", "When chat says a miniboss killed someone", Extras.killRoute, click(m, () -> flip(() -> Extras.killRoute = !Extras.killRoute)));
    m.add(ESP, "Clear route", "Also allows avoided rooms again", "Clear", click(m, dev.targethealth.client.rg.RoutePlanner::clear));
    m.add(ESP, "Door markers", "Doors of your room, open or closed", Extras.doorMarkers, click(m, () -> flip(() -> Extras.doorMarkers = !Extras.doorMarkers)));
    m.add(ESP, "Death pings", "Circles around deaths on the big map", Extras.deathPings, click(m, () -> flip(() -> Extras.deathPings = !Extras.deathPings)));
    m.add(ESP, "Portals left", "How many are left in each circle", Extras.portalLabels, click(m, () -> flip(() -> Extras.portalLabels = !Extras.portalLabels)));
    sw(m, MAP, "Zone on maps", "Red outside, white line where it stops", "mapZone");
    sw(m, MAP, "Teammates on maps", "Their arrows", "mapTeammates");
    sw(m, MAP, "Portals on maps", "Blue and red portals", "mapPortals");
    sw(m, MAP, "Death marks on maps", "The X where someone died", "mapDeaths");
    sw(m, MAP, "Route line", "Your route drawn on the maps", "routeLine");
    sw(m, MAP, "Route markers", "Next door and target in the world", "routeMarkers");
});
boolean timers = Extras.zoneTimer || Extras.portalTimer;
m.group(MAP, "Zone and portals", "Zone and portals", "Position and resize each countdown in Edit HUD", timers,
        click(m, () -> flip(() -> Extras.zoneTimer = Extras.portalTimer = !timers)), () -> {
    m.add(MAP, "Zone timer", "When the zone moves and stops", Extras.zoneTimer, click(m, () -> flip(() -> Extras.zoneTimer = !Extras.zoneTimer)));
    m.add(MAP, "Portal waves", "S is a single portal, C a cluster", Extras.portalTimer, click(m, () -> flip(() -> Extras.portalTimer = !Extras.portalTimer)));
    m.add(MAP, "Edit HUD", "Move the zone timer and portal waves independently", "Open", () -> Minecraft.getInstance().gui.setScreen(Layout.zone(m)));
    m.add(MAP, TIMER_Y, "Sets the vertical position of both timers", Extras.timerY + " px", () -> { });
});
m.add(LOOT, "Swap when full", "First Smart Loot click puts your cheapest in, the next takes the best", Extras.lootSwap,
        click(m, () -> flip(() -> Extras.lootSwap = !Extras.lootSwap)));
sw(m, SALVAGE, "NIC salvage menu", "Replaces the server's screen when you salvage", "salvageMenu");
sw(m, SALVAGE, "Auto-add buttons", "On the server's own salvage and sell screens", "addButtons");
boolean keeps = Extras.keepKnight || Extras.keepSorcerer || Extras.keepShaman;
m.group(SALVAGE, "Salvage and sell", "Salvage and sell", "Auto-add buttons there. Knows unlocked blueprints only", null, () -> { }, () -> {
    m.add(SALVAGE, ADD_DELAY, "Between two items. Drag or scroll", Extras.autoAddDelay + " ms", () -> { });
    m.add(SALVAGE, "Keep Knight blues", "Never auto-added, so you can trade them", Extras.keepKnight, click(m, () -> flip(() -> Extras.keepKnight = !Extras.keepKnight)));
    m.add(SALVAGE, "Keep Sorcerer blues", "Never auto-added, so you can trade them", Extras.keepSorcerer, click(m, () -> flip(() -> Extras.keepSorcerer = !Extras.keepSorcerer)));
    m.add(SALVAGE, "Keep Shaman blues", "Never auto-added, so you can trade them", Extras.keepShaman, click(m, () -> flip(() -> Extras.keepShaman = !Extras.keepShaman)));
    m.add(SALVAGE, "Keep any-class blues", keeps ? "Blues without a class limit, such as rings" : "Needs one of the three above on", Extras.keepAnyClass, click(m, () -> flip(() -> Extras.keepAnyClass = !Extras.keepAnyClass)));
    m.add(SALVAGE, "Keep reforged items", "Never auto-add items with a \u2B50", Extras.keepReforged, click(m, () -> flip(() -> Extras.keepReforged = !Extras.keepReforged)));
});
m.add(ALERTS, "Healing potion reminder", "In a dungeon queue with fewer than 3 in your hotbar", Extras.potionReminder,
        click(m, () -> flip(() -> Extras.potionReminder = !Extras.potionReminder)));
m.add(MAP, "Teammate panel", "Name, class and health under the minimap", Extras.teammatePanel,
        click(m, () -> flip(() -> Extras.teammatePanel = !Extras.teammatePanel)));
m.group(KILL, "Killswitch", "Killswitch", "Turns the chosen features off until pressed again", Extras.killed,
        click(m, Killswitch::toggle), () -> {
    key(m, KILL, KILL_KEY, "Killswitch key", "Works any time no menu is open", Extras.killKey);
    m.add(KILL, "Kills ESP", "Players, their gear, mobs, chests, loot, portals", Extras.killEsp, click(m, () -> flip(() -> Extras.killEsp = !Extras.killEsp)));
    m.add(KILL, "Kills tracers", "All lines, also the bow aim line", Extras.killTracers, click(m, () -> flip(() -> Extras.killTracers = !Extras.killTracers)));
    m.add(KILL, "Kills rare tracker", "Alert and marker", Extras.killRare, click(m, () -> flip(() -> Extras.killRare = !Extras.killRare)));
    m.add(KILL, "Kills boss markers", "Map, minimap and world", Extras.killMarkers, click(m, () -> flip(() -> Extras.killMarkers = !Extras.killMarkers)));
    m.add(KILL, "Kills HP bars", "Over players and mobs", Extras.killHp, click(m, () -> flip(() -> Extras.killHp = !Extras.killHp)));
    m.add(KILL, "Kills arena alerts", "Joins, ambush, outside risk, fights and full gear", Extras.killArena, click(m, () -> flip(() -> Extras.killArena = !Extras.killArena)));
    m.add(KILL, "Kills smart loot", "Auto and smart chest looting", Extras.killLoot, click(m, () -> flip(() -> Extras.killLoot = !Extras.killLoot)));
    m.add(KILL, "Kills block when attacked", "Stops raising the shield", Extras.killBlock, click(m, () -> flip(() -> Extras.killBlock = !Extras.killBlock)));
    m.add(KILL, "Kills auto clicker", "Stops clicking", Extras.killClicker, click(m, () -> flip(() -> Extras.killClicker = !Extras.killClicker)));
    m.add(KILL, "Kills triggerbot", "Stops attacking by itself", Extras.killTrigger, click(m, () -> flip(() -> Extras.killTrigger = !Extras.killTrigger)));
});
m.group(COMBAT, "Block when attacked", "Block when attacked", "Raises a Knight's shield when a player or mob attacks", Extras.autoBlock,
        click(m, () -> flip(() -> Extras.autoBlock = !Extras.autoBlock)), () ->
    m.add(COMBAT, "Shield status", "Your attack button lowers the shield", AutoBlock.status(), click(m, () -> { })));
m.group(COMBAT, "Bow aim line", "Bow aim line", "Shows the arrow's path and where it lands while you draw", Extras.bowAim,
        click(m, () -> flip(() -> Extras.bowAim = !Extras.bowAim)), () -> {
    sw(m, COMBAT, "Arrow path", "The line your arrow will fly", "bowLine");
    sw(m, COMBAT, "Landing marker", "Where it lands and whether it hits", "bowLanding");
});
m.group(COMBAT, "Triggerbot", "Triggerbot", "Attacks by itself when an enemy is in your crosshair", Extras.triggerbot,
        click(m, () -> flip(() -> Extras.triggerbot = !Extras.triggerbot)), () ->
    m.add(COMBAT, TRIGGER_AT, "100% is full damage", Extras.triggerCharge + "%", () -> { }));
m.group(COMBAT, "Auto clicker", "Auto clicker", "Attacks when recharged while you hold attack", Extras.clicker,
        click(m, () -> flip(() -> Extras.clicker = !Extras.clicker)), () -> {
    key(m, COMBAT, CLICK_KEY, "Clicker key", "Unbound uses your attack button", Extras.clickerKey);
    m.add(COMBAT, "Clicker mode", "Toggle mode needs a clicker key", Extras.clickerHold ? "Hold" : "Toggle", click(m, () -> flip(() -> Extras.clickerHold = !Extras.clickerHold)));
    m.add(COMBAT, "Only on a target", "Off also swings at the air", Extras.clickerTargetOnly, click(m, () -> flip(() -> Extras.clickerTargetOnly = !Extras.clickerTargetOnly)));
    m.add(COMBAT, CHARGE, "100% is full damage", Extras.clickerCharge + "%", () -> { });
    m.add(COMBAT, "Weapon speed", "Read from what you hold", AutoClicker.status(), click(m, () -> { }));
});
sw(m, ALERTS, "Low health title", "Big text when your health is low", "healthTitle");
m.group(ALERTS, "Fight nearby", "Fight nearby", "Who, how far and which way, with a marker", Extras.fightAlert, click(m, () -> flip(() -> Extras.fightAlert = !Extras.fightAlert)), () -> {
    sw(m, ALERTS, "Fight title", "Big text with who and which way", "fightTitle");
    sw(m, ALERTS, "Fight marker", "Swords where the fight is", "fightMarker");
});
m.group(ALERTS, "Full blue nearby", "Full blue nearby", "An enemy whose armor is all rare or better", Extras.gearAlert,
        click(m, () -> flip(() -> Extras.gearAlert = !Extras.gearAlert)), () -> {
    sw(m, ALERTS, "Full blue title", "Big text with their name and which way", "gearAlertTitle");
    sw(m, ALERTS, "Full blue sound", "Plays a sound with it", "gearAlertSound");
    m.add(ALERTS, "Test full blue alert", "Shows the title, sound and chat line", "Test", dev.targethealth.client.gear.GearAlert::test);
});
m.group(ALERTS, "Party material requests", "Party material requests", "Tells you how many you have of what they ask for   /needmat", Extras.partyRequests,
        click(m, () -> flip(() -> Extras.partyRequests = !Extras.partyRequests)), () ->
    sw(m, ALERTS, "Request title", "Big text as well as the chat line", "partyTitle"));
m.group(ALERTS, "Arena alerts", "Arena alerts", "Joins, ambush warning, outside risk   /arenaalert", ArenaAlerts.enabled(),
                click(m, ArenaAlerts::toggle), () -> {
            sw(m, ALERTS, "Arena title", "Big text when someone joins or waits", "arenaTitle");
            sw(m, ALERTS, "Outside risk panel", "Who was seen outside, during the fight", "arenaPanel");
            m.add(ALERTS, "Test arena alert", "Shows the title, sound and chat line", "Test", ArenaAlerts::test);
        });
        m.group(BARS, "HP above players", "HP above players", "Health bar over every visible player", Extras.playerHp,
                click(m, () -> flip(() -> Extras.playerHp = !Extras.playerHp)), () -> {
            sw(m, BARS, "Health bar", "The bar over their head", "hpBar");
            sw(m, BARS, "HP number", "The number over the bar", "hpText");
        });
        m.add(BARS, "HP above mobs", "Only if the server sends it, which Ravengard currently does not", Extras.mobHp,
                click(m, () -> flip(() -> Extras.mobHp = !Extras.mobHp)));
        m.add(BARS, "Gilded boss bar", "Gold boss health bar in Ravengard", Extras.gildedBoss,
                click(m, () -> flip(() -> Extras.gildedBoss = !Extras.gildedBoss)));
        graphics(m);
        m.add(ROSTER, "Keep list visible", "Stays up after death, escape and in arenas", Extras.rosterStay,
                click(m, () -> flip(() -> Extras.rosterStay = !Extras.rosterStay)));
        m.add(ROSTER, "Other class levels", "Every class level seen for each player", Extras.rosterClasses,
                click(m, () -> flip(() -> Extras.rosterClasses = !Extras.rosterClasses)));
    }

    /** Every drawing NIC makes, in one place. Search includes the graphics section for each switch. */
    static void graphics(Menu m) {
        sw(m, GRAPHICS, "NIC graphics", "Off hides everything NIC draws while you play", "graphics");
        sw(m, GRAPHICS, "Menu previews", "Allow the optional Preview panel in the header", "previews");

        m.group(GRAPHICS, "Outlines", "Outlines", "Glowing edges through walls", null, null, () -> {
            own(m, "Players", Prefs.enabled, () -> Prefs.enabled = !Prefs.enabled);
            own(m, "Corpses", Prefs.dead, () -> Prefs.dead = !Prefs.dead);
            own(m, "Chests", Chests.enabled, () -> Chests.enabled = !Chests.enabled);
            own(m, "Floor loot", Prefs.floorLoot, () -> Prefs.floorLoot = !Prefs.floorLoot);
            own(m, "Escape portals", Prefs.portals, () -> Prefs.portals = !Prefs.portals);
            sw(m, GRAPHICS, "Mobs", "", "mobOutline");
            sw(m, GRAPHICS, "Minibosses", "", "bossOutline");
        });
        m.group(GRAPHICS, "Above heads", "Above heads", "Health, gear and class", null, null, () -> {
            sw(m, GRAPHICS, "Player health bar", "", "hpBar");
            sw(m, GRAPHICS, "Player HP number", "", "hpText");
            sw(m, GRAPHICS, "Player gear row", "", "gearItems");
            sw(m, GRAPHICS, "Player class icon", "", "gearClass");
            sw(m, GRAPHICS, "Bar in rarity color", "", "gearColor");
            sw(m, GRAPHICS, "Mob health", "", "mobHp");
        });
        m.group(GRAPHICS, "Lines", "Lines", "Tracers and the bow's path", null, null, () -> {
            sw(m, GRAPHICS, "Lines to mobs", "", "tracerMobs");
            sw(m, GRAPHICS, "Lines to players", "", "tracerPlayers");
            sw(m, GRAPHICS, "Lines to chests", "", "tracerChests");
            sw(m, GRAPHICS, "Lines to rare creatures", "", "tracerRare");
            sw(m, GRAPHICS, "Bow arrow path", "", "bowLine");
        });
        m.group(GRAPHICS, "Maps", "Maps", "Minimap and big map", null, null, () -> {
            sw(m, GRAPHICS, "NIC minimap", "Off shows the server's own", "customMap");
            sw(m, GRAPHICS, "Miniboss icons", "", "bossMap");
            sw(m, GRAPHICS, "Zone", "", "mapZone");
            sw(m, GRAPHICS, "Teammate arrows", "", "mapTeammates");
            sw(m, GRAPHICS, "Portals", "", "mapPortals");
            sw(m, GRAPHICS, "Portal counts", "", "portalLabels");
            sw(m, GRAPHICS, "Death marks", "", "mapDeaths");
            sw(m, GRAPHICS, "Death circles", "", "deathPings");
            sw(m, GRAPHICS, "Your route", "", "routeLine");
        });
        m.group(GRAPHICS, "Markers in the world", "Markers in the world", "Icons with a distance", null, null, () -> {
            sw(m, GRAPHICS, "Miniboss places", "", "bossWorld");
            sw(m, GRAPHICS, "Route and next door", "", "routeMarkers");
            sw(m, GRAPHICS, "Doors of your room", "", "doorMarkers");
            sw(m, GRAPHICS, "Rare creatures here", "", "rareMarker");
            sw(m, GRAPHICS, "Fights", "", "fightMarker");
            sw(m, GRAPHICS, "Bow landing", "", "bowLanding");
            own(m, "Floor loot diamonds", Prefs.floorMarker, () -> Prefs.floorMarker = !Prefs.floorMarker);
            own(m, "Kuudra waypoints", nic.kuudra.Waypoints.enabled(), nic.kuudra.Waypoints::toggle);
        });
        m.group(GRAPHICS, "Big titles", "Big titles", "Chat lines and sounds stay", null, null, () -> {
            sw(m, GRAPHICS, "Arena alerts title", "", "arenaTitle");
            sw(m, GRAPHICS, "Fight nearby title", "", "fightTitle");
            sw(m, GRAPHICS, "Full blue nearby title", "", "gearAlertTitle");
            sw(m, GRAPHICS, "Rare creatures title", "", "rareTitle");
            sw(m, GRAPHICS, "Party request title", "", "partyTitle");
            sw(m, GRAPHICS, "Low health title", "", "healthTitle");
            own(m, "Rare loot title", Pickup.show, () -> Pickup.show = !Pickup.show);
            sw(m, GRAPHICS, "Potion reminder", "", "potionReminder");
        });
        m.group(GRAPHICS, "Panels and bars", "Panels and bars", "Everything that stays on screen", null, null, () -> {
            var target = dev.targethealth.client.TargetHealthFeature.config();
            own(m, "Player list panel", Roster.cfg.enabled, () -> { Roster.cfg.enabled = !Roster.cfg.enabled; Roster.dirty = true; Roster.save(); });
            sw(m, GRAPHICS, "Teammates panel", "", "teammatePanel");
            sw(m, GRAPHICS, "Zone countdown", "", "zoneTimer");
            sw(m, GRAPHICS, "Portal countdown", "", "portalTimer");
            sw(m, GRAPHICS, "Outside risk", "", "arenaPanel");
            own(m, "Target health panel", target.enabled, () -> { target.enabled = !target.enabled; saveTarget(); });
            own(m, "Last hit label", LastHit.enabled, () -> LastHit.enabled = !LastHit.enabled);
            own(m, "Status widgets", Prefs.hud, () -> Prefs.hud = !Prefs.hud);
            own(m, "Health and stamina bars", Prefs.align, () -> Prefs.align = !Prefs.align);
            sw(m, GRAPHICS, "Gold boss bar", "", "gildedBoss");
            sw(m, GRAPHICS, "Salvage screen", "", "salvageMenu");
            sw(m, GRAPHICS, "Auto-add button", "", "addButtons");
        });
    }

    /** Target Health keeps its settings file to itself. */
    private static void saveTarget() {
        try {
            var store = dev.targethealth.client.TargetHealthFeature.class.getDeclaredField("store");
            store.setAccessible(true);
            ((dev.targethealth.client.config.ConfigStore) store.get(null)).save();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void own(Menu m, String title, boolean on, Runnable change) { m.add(GRAPHICS, title, "", on, click(m, change)); }

private static void key(Menu m, int section, int id, String title, String hint, int bound) {
    boolean listening = m.listening == id;
    String value = listening ? "Press a key" : bound == 0 ? "Unbound" : InputConstants.Type.KEYBOARD.getOrCreate(bound).getDisplayName().getString();
    m.add(section, title, listening ? m.notice.isEmpty() ? "Esc cancels. Backspace clears." : m.notice : hint, value,
            click(m, () -> { m.listening = id; m.notice = ""; }));
}

/** Takes the next key for one of our rows. False if NIC should handle it. */
public static boolean capture(Menu m, int key) {
    if (m.listening != KILL_KEY && m.listening != CLICK_KEY && m.listening != MAP_KEY) return false;
    m.dirty = true;
    if (key == 41) { m.listening = 0; return true; } // Esc
    boolean clear = key == 42 || key == 76; // Backspace, Delete
    if (!clear && !Prefs.valid(key)) { m.notice = "That key can't be used"; return true; }
    boolean ours = key == Extras.killKey && m.listening != KILL_KEY || key == Extras.clickerKey && m.listening != CLICK_KEY
            || key == Extras.mapKey && m.listening != MAP_KEY;
    if (!clear && (ours || java.util.Arrays.stream(ChatKeys.keys).anyMatch(code -> code == key) || key == Prefs.menuKey || key == Prefs.espKey || key == Prefs.rosterKey || key == Prefs.rosterMenu || key == Zoom.key)) {
        m.notice = "Already used by NIC";
        return true;
    }
    int chosen = clear ? 0 : key;
    if (m.listening == KILL_KEY) Extras.killKey = chosen;
    else if (m.listening == MAP_KEY) Extras.mapKey = chosen;
    else Extras.clickerKey = chosen;
    Extras.save();
    m.listening = 0;
    return true;
}

public static boolean slider(String title) {
    return title.equals(CHARGE) || title.equals(TIMER_Y) || title.equals(ADD_DELAY) || title.equals(TRIGGER_AT);
}

public static int min(String title) { return title.equals(CHARGE) || title.equals(TRIGGER_AT) || title.equals(ADD_DELAY) ? 50 : 16; }

public static int max(String title) { return title.equals(CHARGE) || title.equals(TRIGGER_AT) ? 100 : title.equals(TIMER_Y) ? 300 : 500;
}

public static int value(String title) {
    return title.equals(CHARGE) ? Extras.clickerCharge : title.equals(TRIGGER_AT) ? Extras.triggerCharge : title.equals(TIMER_Y) ? Extras.timerY : Extras.autoAddDelay;
}

public static void set(String title, int value) {
    if (title.equals(CHARGE)) Extras.clickerCharge = Math.clamp(value, 50, 100);
    else if (title.equals(TRIGGER_AT)) Extras.triggerCharge = Math.clamp(value, 50, 100);
    else if (title.equals(TIMER_Y)) { Extras.timerY = Math.clamp(value, 16, 300); RavenWidget.ZONE.resetVertical(); RavenWidget.PORTAL.resetVertical(); }
    else Extras.autoAddDelay = Math.clamp(value, 50, 500);
    Extras.save();
}

private static void markers(Menu m) {
        m.add(ESP, "Marker name", "Click to pick the boss", BOSSES[boss], click(m, () -> boss = (boss + 1) % BOSSES.length));
        m.add(ESP, "Add marker here", note.isEmpty() ? "Marks where you stand with that name" : note, "Add",
                click(m, () -> note = BossMarkers.addHere(BOSSES[boss])));
        for (BossMarkers.Known k : BossMarkers.known()) {
            m.add(ESP, k.name(), k.where(), confirm.equals(k.id()) ? "Sure?" : "Remove", click(m, () -> {
                if (confirm.equals(k.id())) { confirm = ""; BossMarkers.remove(k); }
                else confirm = k.id();
            }));
        }
    }

    /** A switch for a field of Extras. */
    private static void sw(Menu m, int page, String title, String hint, String field) {
        try {
            var f = Extras.class.getField(field);
            m.add(page, title, hint, f.getBoolean(null), click(m, () -> flip(() -> {
                try { f.setBoolean(null, !f.getBoolean(null)); } catch (IllegalAccessException e) { throw new IllegalStateException(e); }
            })));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void flip(Runnable change) {
        change.run();
        Extras.save();
    }

    private static Runnable click(Menu m, Runnable change) {
        return () -> { change.run(); m.dirty = true; };
    }

    public static boolean inRavengard() { return Chests.active(); }

    /** Within the player ESP's range, and not invisible unless the ESP shows those too. */
    public static boolean inEsp(Player self, Player p) {
        return p.distanceToSqr(self) <= Prefs.range * Prefs.range && (Prefs.invisible || !p.isInvisible());
    }

    /** The class in the tab list, read the way the player list does. Null while unknown. */
    public static ClassDef classOf(Minecraft mc, Player p) {
        PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
        if (info == null) return null;
        String text = info.getTabListDisplayName() == null ? "" : info.getTabListDisplayName().getString();
        if (info.getTeam() != null) text += " " + info.getTeam().getPlayerPrefix().getString() + " " + info.getTeam().getPlayerSuffix().getString();
        return Roster.tracker.parser.findClass(Roster.cfg, TextParser.withoutName(ChatFormatting.stripFormatting(text), info.getProfile().name()));
    }

    // ---- player list ----

    /** True for the whole time in a dungeon, dead or alive, in or out of a miniboss arena. */
    public static boolean keepList(Minecraft mc) {
        return Extras.rosterStay && mc.player != null && mc.level != null && Chests.active() && BossMarkers.inDungeon();
    }

/** Where free space starts on the left, next to the player list if that is there. */
public static int leftEdge(Minecraft mc, int guiWidth) {
    return showList(mc) && HudRenderer.lastX < guiWidth / 2 ? HudRenderer.lastX + HudRenderer.lastW + 8 : 6;
}

/** Same, but only while the list is switched on. */
public static boolean showList(Minecraft mc) {
    return Roster.cfg.enabled && keepList(mc);
}

/** Runs after each refresh, which sets every class and level again. */
    public static void afterRefresh(PlayerTracker tracker) {
        for (TrackedPlayer p : tracker.visiblePlayers()) {
            ClassDef now = p.playerClass;
            if (now == null || now.name == null) continue;
            if (p.level != null) ClassLevels.seen(p.name, now.name, p.level);
            else p.level = ClassLevels.level(p.name, now.name);
            String others = Extras.rosterClasses ? ClassLevels.others(p.name, now.name) : "";
            if (others.isEmpty()) continue;
            ClassDef shown = new ClassDef();
            shown.name = now.name + "  " + others;
            shown.color = now.color;
            shown.aliases = now.aliases;
            p.playerClass = shown;
        }
    }

    /** The class icon is looked up by name, so drop the levels again. */
    public static String iconName(String name) {
        int end = name == null ? -1 : name.indexOf("  ");
        return end < 0 ? name : name.substring(0, end);
    }
}
