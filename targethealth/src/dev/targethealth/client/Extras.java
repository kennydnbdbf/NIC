package dev.targethealth.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Settings for the added features that have no file of their own. Every public boolean and int here is saved, except transient ones. */
public final class Extras {
    public static boolean playerHp = true, mobHp = true, gildedBoss = true, bossMarkers = true, rosterStay = true, rosterClasses = true;

    // Lines from the crosshair to whatever each ESP highlights.
    public static boolean tracerMobs = true, tracerPlayers = true, tracerChests = true, tracerRare = true;

    // Rare creatures.
    public static boolean rareTracker = true, rareSound = true;

    // Auto clicker. Key 0 means not set, otherwise the code InputConstants.isKeyDown takes.
    public static boolean autoBlock = true;
    public static boolean clicker = false, clickerHold = true, clickerTargetOnly = true;
    public static int clickerKey = 0, clickerCharge = 100;

    // Triggerbot, apart from the clicker above.
    public static boolean triggerbot = false;
    public static int triggerCharge = 100;

// Map, routes and timers, ported from Ravenguard (MIT).
public static boolean customMap = true, rotateMinimap = true, deathPings = true, portalLabels = true, zoneTimer = true, portalTimer = true;
public static boolean teammatePanel = true, doorMarkers = false, killRoute = true;
public static int mapKey = 16; // M
public static int timerY = 52; // GUI pixels from the top, below ravenutils' defense and damage numbers

// Salvage and sell buttons, blues kept for friends, potion reminder.
public static int autoAddDelay = 50; // milliseconds between two items
public static boolean keepKnight = false, keepSorcerer = false, keepShaman = false, keepAnyClass = true, keepReforged = true;
public static boolean potionReminder = true;
// One switch for each thing NIC draws. graphics hides all of them at once.
public static boolean graphics = true, previews = false;
public static boolean gearItems = true, gearClass = true, gearColor = true, hpBar = true, hpText = true;
public static boolean mobOutline = true, bossOutline = true;
public static boolean mapZone = true, mapTeammates = true, mapPortals = true, mapDeaths = true, routeMarkers = true, routeLine = true;
public static boolean bossMap = true, bossWorld = true;
public static boolean rareTitle = true, rareMarker = true, arenaTitle = true, arenaPanel = true, fightTitle = true, fightMarker = true;
public static boolean bowLine = true, bowLanding = true, addButtons = true, salvageMenu = true;
public static boolean gearAlert = true, gearAlertTitle = true, gearAlertSound = true;
public static boolean partyRequests = true, partyTitle = true, healthTitle = true;
public static boolean fightAlert = true;
public static boolean bowAim = true, lootSwap = true, playerGear = true;

// Killswitch: which groups it turns off, and whether it is active now.
    public static int killKey = 14; // K
    public static boolean killEsp = true, killTracers = true, killRare = true, killMarkers = true, killHp = false, killArena = false, killLoot = true, killBlock = true, killClicker = true, killTrigger = true;
    public static transient boolean killed;

    static {
        if (Files.exists(file())) try (Reader in = Files.newBufferedReader(file())) {
            Properties p = new Properties();
            p.load(in);
            for (Field f : Extras.class.getFields()) {
                String value = saved(f) ? p.getProperty(f.getName()) : null;
                if (value == null) continue;
                if (f.getType() == boolean.class) f.setBoolean(null, Boolean.parseBoolean(value));
                else f.setInt(null, Integer.parseInt(value));
            }
            if (p.getProperty("triggerbot") == null) triggerbot = clicker && clickerKey == 0; // up to 4.3.4 that was the triggerbot
            triggerCharge = Math.clamp(triggerCharge, 50, 100);
            clickerCharge = Math.clamp(clickerCharge, 50, 100);
            timerY = Math.clamp(timerY, 16, 300);
            autoAddDelay = Math.clamp(autoAddDelay, 50, 500);
        } catch (IOException | ReflectiveOperationException | IllegalArgumentException e) {
            LoggerFactory.getLogger("targethealth").warn("Could not read extra settings, using defaults", e);
        }
    }

    private Extras() { }

    /** True while the killswitch is on and covers this group. */
    public static boolean off(boolean group) { return killed && group; }

    /** Whether a drawing of this group must stay away: the killswitch covers it, or all graphics are switched off. */
    public static boolean hidden(boolean group) { return !graphics || off(group); }

    private static boolean saved(Field f) {
        int m = f.getModifiers();
        return Modifier.isStatic(m) && !Modifier.isFinal(m) && !Modifier.isTransient(m);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("targethealth-extras.properties");
    }

    public static void save() {
        Properties p = new Properties();
        try (Writer out = Files.newBufferedWriter(file())) {
            for (Field f : Extras.class.getFields()) if (saved(f)) p.setProperty(f.getName(), String.valueOf(f.get(null)));
            p.store(out, null);
        } catch (IOException | ReflectiveOperationException e) {
            LoggerFactory.getLogger("targethealth").error("Could not save extra settings", e);
        }
    }
}
