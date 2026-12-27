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
    public static final String MOB_RANGE = "Mob range", TRACER_RANGE = "Tracer range", CHARGE = "Click at charge", TIMER_Y = "Timer height", ADD_DELAY = "Auto-add delay", TRIGGER_AT = "Trigger at charge";
    private static final int KILL_KEY = 101, CLICK_KEY = 102, MAP_KEY = 103; // above NIC's own key slots
    private static final int ESP = 0, ALERTS = 11, MISC = 12, LOOT = 10, ROSTER = 15, COMBAT = 16, MAP = 17; // 4.3.0 puts miniboss markers on its Map page and the clicker on Combat
    private static final String[] BOSSES = {"Hobgoblin", "Killer Plant", "Goblin Demon", "Goblin Chief", "Priest", "Jailer", "Bookkeeper", "Bandits", "Larry", "Guardian",
            "Iron Core", "Cursed Knight", "Wraith", "Skeletree"};
    private static int boss;
    private static String confirm = ""; // the marker whose Remove was clicked once
    private static String note = "";

    private NicExtras() { }

    // ---- /nic menu ----

    public static void esp(Menu m) {
        m.group(ESP, "Mob ESP", "Mob ESP", "Orange mobs, purple bosses   /mobesp", MobEsp.enabled(),
                click(m, MobEsp::toggle), () ->
                m.add(ESP, MOB_RANGE, "Drag or scroll", MobEsp.range() + " blocks", () -> { }));
    }

    public static void rest(Menu m) {
        m.add(ESP, "Player gear", "Gear, class icon and a bar in their main rarity, through walls. Uses Player range", Extras.playerGear,
                click(m, () -> flip(() -> Extras.playerGear = !Extras.playerGear)));
        m.group(ESP, "Miniboss markers", "Miniboss markers", "On the map, minimap and in the world   /bossmap", Extras.bossMarkers,
                click(m, () -> flip(() -> Extras.bossMarkers = !Extras.bossMarkers)), () -> markers(m));
boolean lines = Extras.tracerMobs || Extras.tracerPlayers || Extras.tracerChests || Extras.tracerRare;
m.group(ESP, "Tracers", "Tracers", "Lines from your crosshair to what the ESPs show", lines,
        click(m, () -> flip(() -> Extras.tracerMobs = Extras.tracerPlayers = Extras.tracerChests = Extras.tracerRare = !lines)), () -> {
    m.add(ESP, "Mob tracers", "Needs Mob ESP on", Extras.tracerMobs, click(m, () -> flip(() -> Extras.tracerMobs = !Extras.tracerMobs)));
    m.add(ESP, "Player tracers", "Needs player ESP on", Extras.tracerPlayers, click(m, () -> flip(() -> Extras.tracerPlayers = !Extras.tracerPlayers)));
    m.add(ESP, "Chest tracers", "Needs chest ESP on", Extras.tracerChests, click(m, () -> flip(() -> Extras.tracerChests = !Extras.tracerChests)));
    m.add(ESP, "Rare creature tracers", "Needs the rare tracker on", Extras.tracerRare, click(m, () -> flip(() -> Extras.tracerRare = !Extras.tracerRare)));
    m.add(ESP, TRACER_RANGE, "Drag or scroll", Extras.tracerRange + " blocks", () -> { });
});
m.group(ALERTS, "Rare creatures", "Rare creatures", "Alert, marker and line for Mini and Silver Mimics", Extras.rareTracker,
        click(m, RareMobs::toggle), () -> {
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
});
boolean timers = Extras.zoneTimer || Extras.portalTimer;
m.group(MISC, "Zone and portals", "Zone and portals", "Countdown box on the left", timers,
        click(m, () -> flip(() -> Extras.zoneTimer = Extras.portalTimer = !timers)), () -> {
    m.add(MISC, "Zone timer", "When the zone moves and stops", Extras.zoneTimer, click(m, () -> flip(() -> Extras.zoneTimer = !Extras.zoneTimer)));
    m.add(MISC, "Portal waves", "S is a single portal, C a cluster", Extras.portalTimer, click(m, () -> flip(() -> Extras.portalTimer = !Extras.portalTimer)));
    m.add(MISC, TIMER_Y, "Drag or scroll", Extras.timerY + " px", () -> { });
});
m.add(LOOT, "Swap when full", "First Smart Loot click puts your cheapest in, the next takes the best", Extras.lootSwap,
        click(m, () -> flip(() -> Extras.lootSwap = !Extras.lootSwap)));
boolean keeps = Extras.keepKnight || Extras.keepSorcerer || Extras.keepShaman;
m.group(MISC, "Salvage and sell", "Salvage and sell", "Auto-add buttons there. Knows unlocked blueprints only", null, () -> { }, () -> {
    m.add(MISC, ADD_DELAY, "Between two items. Drag or scroll", Extras.autoAddDelay + " ms", () -> { });
    m.add(MISC, "Keep Knight blues", "Never auto-added, so you can trade them", Extras.keepKnight, click(m, () -> flip(() -> Extras.keepKnight = !Extras.keepKnight)));
    m.add(MISC, "Keep Sorcerer blues", "Never auto-added, so you can trade them", Extras.keepSorcerer, click(m, () -> flip(() -> Extras.keepSorcerer = !Extras.keepSorcerer)));
    m.add(MISC, "Keep Shaman blues", "Never auto-added, so you can trade them", Extras.keepShaman, click(m, () -> flip(() -> Extras.keepShaman = !Extras.keepShaman)));
    m.add(MISC, "Keep any-class blues", keeps ? "Blues without a class limit, such as rings" : "Needs one of the three above on", Extras.keepAnyClass, click(m, () -> flip(() -> Extras.keepAnyClass = !Extras.keepAnyClass)));
    m.add(MISC, "Keep reforged items", "Never auto-add items with a \u2B50", Extras.keepReforged, click(m, () -> flip(() -> Extras.keepReforged = !Extras.keepReforged)));
});
m.add(MISC, "Healing potion reminder", "In a dungeon queue with fewer than 3 in your hotbar", Extras.potionReminder,
        click(m, () -> flip(() -> Extras.potionReminder = !Extras.potionReminder)));
m.add(MISC, "Teammate panel", "Name, class and health under the minimap", Extras.teammatePanel,
        click(m, () -> flip(() -> Extras.teammatePanel = !Extras.teammatePanel)));
m.group(MISC, "Killswitch", "Killswitch", "Turns the chosen features off until pressed again", Extras.killed,
        click(m, Killswitch::toggle), () -> {
    key(m, MISC, KILL_KEY, "Killswitch key", "Works any time no menu is open", Extras.killKey);
    m.add(MISC, "Kills ESP", "Players, their gear, mobs, chests, loot, portals", Extras.killEsp, click(m, () -> flip(() -> Extras.killEsp = !Extras.killEsp)));
    m.add(MISC, "Kills tracers", "All lines, also the bow aim line", Extras.killTracers, click(m, () -> flip(() -> Extras.killTracers = !Extras.killTracers)));
    m.add(MISC, "Kills rare tracker", "Alert and marker", Extras.killRare, click(m, () -> flip(() -> Extras.killRare = !Extras.killRare)));
    m.add(MISC, "Kills boss markers", "Map, minimap and world", Extras.killMarkers, click(m, () -> flip(() -> Extras.killMarkers = !Extras.killMarkers)));
    m.add(MISC, "Kills HP bars", "Over players and mobs", Extras.killHp, click(m, () -> flip(() -> Extras.killHp = !Extras.killHp)));
    m.add(MISC, "Kills arena alerts", "Joins, ambush, outside risk and fights", Extras.killArena, click(m, () -> flip(() -> Extras.killArena = !Extras.killArena)));
    m.add(MISC, "Kills smart loot", "Auto and smart chest looting", Extras.killLoot, click(m, () -> flip(() -> Extras.killLoot = !Extras.killLoot)));
    m.add(MISC, "Kills block when attacked", "Stops raising the shield", Extras.killBlock, click(m, () -> flip(() -> Extras.killBlock = !Extras.killBlock)));
    m.add(MISC, "Kills auto clicker", "Stops clicking", Extras.killClicker, click(m, () -> flip(() -> Extras.killClicker = !Extras.killClicker)));
    m.add(MISC, "Kills triggerbot", "Stops attacking by itself", Extras.killTrigger, click(m, () -> flip(() -> Extras.killTrigger = !Extras.killTrigger)));
});
m.group(COMBAT, "Block when attacked", "Block when attacked", "Raises a Knight's shield when a player or mob attacks", Extras.autoBlock,
        click(m, () -> flip(() -> Extras.autoBlock = !Extras.autoBlock)), () ->
    m.add(COMBAT, "Shield status", "Your attack button lowers the shield", AutoBlock.status(), click(m, () -> { })));
m.add(COMBAT, "Bow aim line", "Shows the arrow's path and where it lands while you draw", Extras.bowAim,
        click(m, () -> flip(() -> Extras.bowAim = !Extras.bowAim)));
m.group(COMBAT, "Triggerbot", "Triggerbot", "Attacks by itself when an enemy is in your crosshair", Extras.triggerbot,
        click(m, () -> flip(() -> Extras.triggerbot = !Extras.triggerbot)), () ->
    m.add(COMBAT, TRIGGER_AT, "100% is full damage", Extras.triggerCharge + "%", () -> { }));
m.group(MISC, "Auto clicker", "Auto clicker", "Attacks when recharged while you hold attack", Extras.clicker,
        click(m, () -> flip(() -> Extras.clicker = !Extras.clicker)), () -> {
    key(m, MISC, CLICK_KEY, "Clicker key", "Unbound uses your attack button", Extras.clickerKey);
    m.add(MISC, "Clicker mode", "Toggle mode needs a clicker key", Extras.clickerHold ? "Hold" : "Toggle", click(m, () -> flip(() -> Extras.clickerHold = !Extras.clickerHold)));
    m.add(MISC, "Only on a target", "Off also swings at the air", Extras.clickerTargetOnly, click(m, () -> flip(() -> Extras.clickerTargetOnly = !Extras.clickerTargetOnly)));
    m.add(MISC, CHARGE, "100% is full damage", Extras.clickerCharge + "%", () -> { });
    m.add(MISC, "Weapon speed", "Read from what you hold", AutoClicker.status(), click(m, () -> { }));
});
m.add(ALERTS, "Fight nearby", "Who, how far and which way, with a marker", Extras.fightAlert, click(m, () -> flip(() -> Extras.fightAlert = !Extras.fightAlert)));
m.group(ALERTS, "Arena alerts", "Arena alerts", "Joins, ambush warning, outside risk   /arenaalert", ArenaAlerts.enabled(),
                click(m, ArenaAlerts::toggle), () ->
                m.add(ALERTS, "Test arena alert", "Shows the title, sound and chat line", "Test", ArenaAlerts::test));
        m.add(MISC, "HP above players", "Health bar over every visible player", Extras.playerHp,
                click(m, () -> flip(() -> Extras.playerHp = !Extras.playerHp)));
        m.add(MISC, "HP above mobs", "Only if the server sends it, which Ravengard currently does not", Extras.mobHp,
                click(m, () -> flip(() -> Extras.mobHp = !Extras.mobHp)));
        m.add(MISC, "Gilded boss bar", "Gold boss health bar in Ravengard", Extras.gildedBoss,
                click(m, () -> flip(() -> Extras.gildedBoss = !Extras.gildedBoss)));
        m.add(ROSTER, "Keep list visible", "Stays up after death, escape and in arenas", Extras.rosterStay,
                click(m, () -> flip(() -> Extras.rosterStay = !Extras.rosterStay)));
        m.add(ROSTER, "Other class levels", "Every class level seen for each player", Extras.rosterClasses,
                click(m, () -> flip(() -> Extras.rosterClasses = !Extras.rosterClasses)));
    }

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
    if (!clear && (ours || key == Prefs.menuKey || key == Prefs.espKey || key == Prefs.rosterKey || key == Prefs.rosterMenu || key == Zoom.key)) {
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
    return title.equals(MOB_RANGE) || title.equals(TRACER_RANGE) || title.equals(CHARGE) || title.equals(TIMER_Y) || title.equals(ADD_DELAY) || title.equals(TRIGGER_AT);
}

public static int min(String title) { return title.equals(CHARGE) || title.equals(TRIGGER_AT) || title.equals(ADD_DELAY) ? 50 : title.equals(TIMER_Y) ? 16 : 8; }

public static int max(String title) { return title.equals(CHARGE) || title.equals(TRIGGER_AT) ? 100 : title.equals(TIMER_Y) ? 300 : title.equals(ADD_DELAY) ? 500 : 128;
}

public static int value(String title) {
    return title.equals(MOB_RANGE) ? MobEsp.range() : title.equals(CHARGE) ? Extras.clickerCharge : title.equals(TRIGGER_AT) ? Extras.triggerCharge : title.equals(TIMER_Y) ? Extras.timerY : title.equals(ADD_DELAY) ? Extras.autoAddDelay : Extras.tracerRange;
}

public static void set(String title, int value) {
    if (title.equals(MOB_RANGE)) { MobEsp.setRange(value); return; }
    if (title.equals(CHARGE)) Extras.clickerCharge = Math.clamp(value, 50, 100);
    else if (title.equals(TRIGGER_AT)) Extras.triggerCharge = Math.clamp(value, 50, 100);
    else if (title.equals(TIMER_Y)) Extras.timerY = Math.clamp(value, 16, 300);
    else if (title.equals(ADD_DELAY)) Extras.autoAddDelay = Math.clamp(value, 50, 500);
    else Extras.tracerRange = Math.clamp(value, 8, 128);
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
