// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import dev.targethealth.client.Extras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.scores.TeamColor;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shows your teammates in one box below the minimap, in place of Ravengard's own two bars. For each the name, and below it
 * a triangle in the color of
 * their arrow on the map, the first letter of their class in the color of that class, and their health.
 *
 * Only health that Ravengard already shows is used: the sidebar holds a bar for each teammate whose color is their
 * health in 40 steps. The first bar belongs to the first teammate marker on the map, the second to the
 * second.
 */
public final class TeammatePanel {
    private static final int TEAMMATES = 2;
    /** Ravengard's bars have this many steps, whatever the real health is. */
    private static final int BAR_STEPS = 40;
    private static final String[] MARKERS = {"\uE103", "\uE106"};
    private static final String HEALTH = "\uE00A";
    private static final String DISCONNECTED = "\uF25C";
    /** The tab list shows one before each player's name. The names below are in the same order. */
    private static final String CLASS_ICONS = "\uE225\uE226\uE227\uE228\uE229\uE22A";
    private static final String CLASS_LETTERS = "AKHWMS";
    private static final int[] CLASS_COLORS = {0xFFB57BFF, 0xFFD8DEE9, 0xFFC6DB4E, 0xFFFF7A4D, 0xFFFF8AD8, 0xFF4FD6C4};
    /** The colors of the two arrows on Ravengard's map. */
    private static final int[] MARKER_COLORS = {0xFF4B9BFF, 0xFF5FCE51};
    private static final int RED = 0xFFFF5A46;
    private static final int GREEN = 0xFF5FEC7B;
    private static final String BAR_PARTS = "\uE008\uE009\uE00A\uF25C";
    /** The map is a bit behind, so a teammate can be this far from their marker. */
    private static final double MARKER_DISTANCE = 4;
    /** Someone who happens to walk past a teammate must not get many points. */
    private static final float NOT_GLOWING = 0.1F;
    private static final float SURE_POINTS = 2;
    private static final Pattern TEAM_CHAT = Pattern.compile("\\[TEAM] .*?(\\w{2,16}) \\W*\\d+: .*");
    /** For each marker, how long each player was close to it. */
    private static final List<Map<String, Float>> POINTS = List.of(new HashMap<>(), new HashMap<>());
    /** Names of teammates, without knowing yet who is who. */
    private static final Set<String> TEAM_NAMES = new HashSet<>();
    /** The players who glow right now, or are in your room before the round, and how many times in a row it was the same ones. */
    private static Set<String> glowing = Set.of();
    private static int sameGlowing;
    private static final int SURE_GLOWING = 10;
    /** Each team starts in a room of its own. */
    private static final double START_ROOM_BLOCKS = 24;
    private static final Pattern DEFEATED = Pattern.compile("(\\w{1,16}) was defeated by .+!");
    private static final Pattern ESCAPED = Pattern.compile("(\\w{1,16}) has escaped with 👑[\\d,]+!");

    private static final int TEXT = 0xFFFFFFFF;
    private static final int GRAY = 0xFF9A9AA8;
    private static final int DARK = 0xFF1B1B29;
    private static final int BAR_WIDTH = 89;
    /** Wide enough for the longest name, so the box never changes its size. */
    private static final int WIDTH = 112;
    private static final int HEIGHT = 20;
    /** From one teammate to the next. */
    private static final int NEXT = 25;
    /** How far the frame sticks out. */
    private static final int FRAME = 8;
    private static final int NAME_HEIGHT = 11;
    /** In the color of the teammate's arrow on the map. */
    private static final String MAP_SYMBOL = "▲";
    private static final int MISSING_HEALTH = 0xFF5C5C5C;
    private static final int LETTER_X = 12;
    private static final int BAR_X = 22;
    /** Under the minimap but clear of your health bar, and below both of the lines Ravengard can show there. */
    private static final int CENTER_FROM_RIGHT = 77;
    private static final int TOP = 240;

    enum Status { PLAYING, DEAD, ESCAPED, LEFT }

    /** The name and class are empty if they aren't known yet. The class is one of CLASS_ICONS. */
    record Teammate(int index, String name, String classIcon, int health, Status status) {
        String letter() {
            return classLetter(classIcon);
        }

        int classColor() {
            return status != Status.PLAYING ? GRAY : TeammatePanel.classColor(classIcon);
        }
    }

    /** Who each marker belongs to. Kept for the whole game, because teammates far away aren't loaded. */
    private static final String[] NAMES = {"", ""};
    private static final String[] CLASSES = {"", ""};
    /** Whether a name is certain, or only the best guess so far. */
    private static final boolean[] SURE = new boolean[TEAMMATES];
    /** Names of everyone who died or escaped, from the chat. Dead players can be brought back. */
    private static final Set<String> DEAD = new HashSet<>();
    private static final Set<String> GONE = new HashSet<>();
    /** Whether there is a real teammate for each bar. Without this, empty places would show up when you play alone. */
    private static final boolean[] PRESENT = new boolean[TEAMMATES];
    /** What you last queued for. The message comes before you are moved to the game's server, so onJoin keeps this. */
    private static boolean solo;
    private static final Pattern QUEUED = Pattern.compile("Successfully queued for Ravengard Dungeon (\\w+)!");
    private static final int[] HEALTH_BEFORE = new int[TEAMMATES];
    private static List<Teammate> teammates = List.of();
    private static int ticks;
    private static final int FIND_TICKS = 2;
    /** The part of the difference the bars move each tick. */
    private static final float SPEED = 0.35F;
    private static final float[] SHOWN = new float[TEAMMATES];
    private static final int LOW_HEALTH = 0xFFE24B4B;
    private static final int FULL_HEALTH = 0xFF5FCE51;

    private TeammatePanel() {
    }

    public static void onJoin() {
        for (int index = 0; index < TEAMMATES; index++) {
            NAMES[index] = "";
            CLASSES[index] = "";
            SURE[index] = false;
            PRESENT[index] = false;
            POINTS.get(index).clear();
        }
        TEAM_NAMES.clear();
        glowing = Set.of();
        sameGlowing = 0;
        DEAD.clear();
        GONE.clear();
        teammates = List.of();
    }

    /** Everyone in the game gets these messages. */
    public static void onMessage(String message) {
        String text = message.replaceAll("§.", "").strip();
        Matcher defeated = DEFEATED.matcher(text);
        Matcher escaped = ESCAPED.matcher(text);
        Matcher queued = QUEUED.matcher(text);
        Matcher teamChat = TEAM_CHAT.matcher(text);
        // A party leader's queue message only reaches the leader, but every solo game says this right after the start
        if (text.equals("The game starts in 1 second!")) {
            solo = false;
        } else if (text.equals("SOLO BUFF")) {
            solo = true;
        } else if (queued.matches()) {
            solo = queued.group(1).toLowerCase(Locale.ROOT).startsWith("solo");
        } else if (teamChat.matches()) {
            LocalPlayer you = Minecraft.getInstance().player;
            if (you != null && !teamChat.group(1).equals(nameOf(you))) {
                TEAM_NAMES.add(teamChat.group(1));
            }
        } else if (defeated.matches()) {
            DEAD.add(defeated.group(1));
        } else if (escaped.matches()) {
            GONE.add(escaped.group(1));
        }
    }

    public static void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            return;
        }
        if (++ticks % FIND_TICKS == 0 && !solo && MapView.isAvailable()) {
            findPlayers(client);
        }
        slide();
        if (ticks % 5 != 0) {
            return;
        }
        int[] health = {-1, -1};
        boolean[] disconnected = new boolean[TEAMMATES];
        for (Component line : PortalMarkers.sidebarLines(client)) {
            readBars(line, health, disconnected);
        }
        if (solo || health[0] < 0 && health[1] < 0 && !MapView.isAvailable()) {
            teammates = List.of();
            return;
        }
        List<Teammate> found = new ArrayList<>();
        for (int index = 0; index < TEAMMATES; index++) {
            // A wrong guess doesn't matter while both have the same health. After that, better no name than a wrong one.
            boolean known = SURE[index] || health[0] == health[1];
            String name = known ? NAMES[index] : "";
            if (!name.isEmpty() && (CLASSES[index].isEmpty() || !SURE[index])) {
                CLASSES[index] = classOf(client, name);
            }
            Status status = status(name, health[index], HEALTH_BEFORE[index], disconnected[index]);
            HEALTH_BEFORE[index] = health[index];
            // A living teammate has an arrow on the map. Empty places are shown as disconnected all game.
            PRESENT[index] |= !NAMES[index].isEmpty() || health[index] > 0 && !disconnected[index] && hasMarker(client, index);
            // The bar can be missing for someone who is out of the game
            if (PRESENT[index] && (health[index] >= 0 || status != Status.PLAYING)) {
                found.add(new Teammate(index, name, known ? CLASSES[index] : "", Math.max(health[index], 0), status));
            }
        }
        teammates = found;
    }

    private static boolean hasMarker(Minecraft client, int index) {
        return !PortalMarkers.find(TabScreen.header, MARKERS[index]).isEmpty()
                || PortalMarkers.sidebarLines(client).stream().anyMatch(line -> !PortalMarkers.find(line, MARKERS[index]).isEmpty());
    }

    private static Status status(String name, int health, int healthBefore, boolean disconnected) {
        if (health > 0 && healthBefore <= 0) {
            // Brought back
            DEAD.remove(name);
        }
        if (GONE.contains(name)) {
            return Status.ESCAPED;
        }
        if (disconnected) {
            return Status.LEFT;
        }
        return health == 0 || health < 0 && DEAD.contains(name) ? Status.DEAD : Status.PLAYING;
    }

    /** The last part of the color says which teammate, the first part is their health. */
    private static void readBars(Component line, int[] health, boolean[] disconnected) {
        line.visit((Style style, String text) -> {
            if (style.getColor() != null && (text.equals(HEALTH) || text.equals(DISCONNECTED))) {
                int color = style.getColor().getValue();
                int index = color & 0xFF;
                if (index < TEAMMATES && text.equals(HEALTH)) {
                    health[index] = Math.min(color >> 16, BAR_STEPS);
                } else if (index < TEAMMATES) {
                    disconnected[index] = true;
                }
            }
            return Optional.empty();
        }, Style.EMPTY);
    }

    /**
     * The map has a marker for each teammate. Everyone who is at a marker's place collects points for it, and whoever has
     * clearly more points than the others is that teammate. That way it also works for two teammates who stand close
     * together, as long as one of them moves a bit. Teammates glow, so players who glow get points faster.
     */
    private static void findPlayers(Minecraft client) {
        collectNames(client);
        Set<String> choices = new HashSet<>();
        for (int index = 0; index < TEAMMATES; index++) {
            List<PortalMarkers.Marker> found = PortalMarkers.find(TabScreen.header, MARKERS[index]);
            if (!found.isEmpty()) {
                for (Player player : client.level.players()) {
                    double distance = distance(player, found.getFirst());
                    if (player != client.player && distance < MARKER_DISTANCE) {
                        float points = (float) (1 - distance / MARKER_DISTANCE) * (player.isCurrentlyGlowing() ? 1 : NOT_GLOWING);
                        POINTS.get(index).merge(nameOf(player), points, Float::sum);
                    }
                }
            }
            choices.addAll(POINTS.get(index).keySet());
        }
        // Nobody is a choice too
        choices.add("");
        float most = -1;
        String[] best = {"", ""};
        for (String first : choices) {
            for (String second : choices) {
                if ((first.isEmpty() || !first.equals(second)) && points(0, first) + points(1, second) > most) {
                    most = points(0, first) + points(1, second);
                    best = new String[]{first, second};
                }
            }
        }
        float[] next = {0, 0};
        for (String first : choices) {
            for (String second : choices) {
                if (first.isEmpty() || !first.equals(second)) {
                    float total = points(0, first) + points(1, second);
                    next[0] = first.equals(best[0]) ? next[0] : Math.max(next[0], total);
                    next[1] = second.equals(best[1]) ? next[1] : Math.max(next[1], total);
                }
            }
        }
        for (int index = 0; index < TEAMMATES; index++) {
            boolean sure = !best[index].isEmpty() && most - next[index] >= SURE_POINTS;
            if (best[index].isEmpty()) {
                // Before the round starts, the map doesn't show where they are yet
                String other = best[1 - index];
                best[index] = TEAM_NAMES.stream().filter(name -> !name.equals(other)).sorted().findFirst().orElse("");
            }
            setName(index, best[index], sure);
        }
        // If one is certain and both names are known, so is the other
        for (int index = 0; index < TEAMMATES; index++) {
            String other = NAMES[1 - index];
            if (SURE[1 - index] && !SURE[index] && TEAM_NAMES.size() == TEAMMATES && TEAM_NAMES.contains(other)) {
                setName(index, TEAM_NAMES.stream().filter(name -> !name.equals(other)).findFirst().orElseThrow(), true);
            }
        }
    }

    private static float points(int index, String name) {
        return POINTS.get(index).getOrDefault(name, 0F);
    }

    private static void setName(int index, String name, boolean sure) {
        if (!name.equals(NAMES[index])) {
            CLASSES[index] = "";
        }
        NAMES[index] = name;
        SURE[index] = sure;
    }

    /**
     * Teammates are outlined in green, and Minecraft takes that color from their scoreboard team. The server sends those
     * teams for everyone, also for players who are far away. More than two names would mean that green is used for
     * something else too, so then they don't count.
     */
    private static void collectNames(Minecraft client) {
        String you = nameOf(client.player);
        Set<String> green = new HashSet<>();
        for (PlayerTeam team : client.level.getScoreboard().getPlayerTeams()) {
            if (team.getColor().equals(Optional.of(TeamColor.GREEN))) {
                for (String name : team.getPlayers()) {
                    if (!name.equals(you) && client.getConnection() != null && client.getConnection().getPlayerInfo(name) != null) {
                        green.add(name);
                    }
                }
            }
        }
        if (green.size() <= TEAMMATES) {
            TEAM_NAMES.addAll(green);
        }
        Set<String> glowingNow = new HashSet<>();
        Set<String> nearby = new HashSet<>();
        for (Player player : client.level.players()) {
            if (player != client.player && !player.isSpectator() && player.distanceTo(client.player) < START_ROOM_BLOCKS) {
                nearby.add(nameOf(player));
            }
            if (player != client.player && player.isCurrentlyGlowing()) {
                glowingNow.add(nameOf(player));
            }
        }
        if (ZoneTimer.isBeforeRound() && glowingNow.size() != TEAMMATES && nearby.size() == TEAMMATES) {
            glowingNow = nearby;
        }
        // All 21 players are in one place for a moment when you join, and arrive one after another
        sameGlowing = glowingNow.equals(glowing) ? sameGlowing + 1 : 0;
        glowing = glowingNow;
        Set<String> together = new HashSet<>(TEAM_NAMES);
        together.addAll(glowing);
        if (sameGlowing >= SURE_GLOWING && together.size() <= TEAMMATES) {
            TEAM_NAMES.addAll(glowing);
        }
    }

    /** Empty if nobody was found. While it isn't certain which teammate is which, the two can be the wrong way around. */
    public static String nameOf(int index) {
        return NAMES[index];
    }

    /** Whether this is one of your teammates. */
    public static boolean isTeammate(Player player) {
        String name = nameOf(player);
        return player.isCurrentlyGlowing() || TEAM_NAMES.contains(name) || teammates.stream().anyMatch(teammate -> teammate.name().equals(name));
    }

    /** Not just a guess, and still in the game. */
    public static boolean isCertain(Player player) {
        String name = nameOf(player);
        for (Teammate teammate : teammates) {
            if (teammate.name().equals(name)) {
                return teammate.status() == Status.PLAYING && (SURE[teammate.index()] || TEAM_NAMES.contains(name));
            }
        }
        return TEAM_NAMES.contains(name) && !DEAD.contains(name) && !GONE.contains(name);
    }

    private static double distance(Player player, PortalMarkers.Marker marker) {
        return Math.hypot(player.getX() - marker.worldX(), player.getZ() - marker.worldZ());
    }

    private static String nameOf(Player player) {
        return player.getGameProfile().name();
    }

    /** The first letter of the class. Sorcerer is M for mage, because shaman has the S. */
    public static String classLetter(String classIcon) {
        return classIcon.isEmpty() ? "?" : String.valueOf(CLASS_LETTERS.charAt(CLASS_ICONS.indexOf(classIcon)));
    }

    public static int classColor(String classIcon) {
        return classIcon.isEmpty() ? GRAY : CLASS_COLORS[CLASS_ICONS.indexOf(classIcon)];
    }

    /** One of CLASS_ICONS, or empty. The player list says it for everyone in the game. */
    public static String classOf(Minecraft client, String name) {
        if (client.getConnection() == null) {
            return "";
        }
        for (PlayerInfo info : client.getConnection().getOnlinePlayers()) {
            String entry = client.gui.hud.getTabList().getNameForDisplay(info).getString();
            // The whole name, so "Sam" doesn't match "Sam123"
            if (List.of(entry.split("\\W+")).contains(name)) {
                for (String icon : CLASS_ICONS.split("")) {
                    if (entry.contains(icon)) {
                        return icon;
                    }
                }
            }
        }
        return "";
    }

    public static boolean isSolo() {
        return solo;
    }

    public static boolean isShown() {
        return Extras.graphics && Extras.teammatePanel && !teammates.isEmpty();
    }

    /** Ravengard's bars are the last characters of their line, so nothing else moves without them. */
    public static Component withoutBars(Component line) {
        if (!line.getString().contains(HEALTH)) {
            return line;
        }
        MutableComponent rest = Component.empty();
        line.visit((Style style, String text) -> {
            if (text.length() != 1 || !BAR_PARTS.contains(text)) {
                rest.append(Component.literal(text).withStyle(style));
            }
            return Optional.empty();
        }, Style.EMPTY);
        return rest;
    }

    /** Moves toward the real health a bit each tick, so the bars slide instead of jumping. */
    private static void slide() {
        for (Teammate teammate : teammates) {
            SHOWN[teammate.index()] += (teammate.health() - SHOWN[teammate.index()]) * SPEED;
        }
    }

    /** Red when low, green when full, and gray where health is missing. Health goes from 0 to 1. */
    public static void drawBar(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float health) {
        HudStyle.rectangle(graphics, x - 1, y - 1, width + 2, height + 2, DARK);
        HudStyle.rectangle(graphics, x, y, width, height, MISSING_HEALTH);
        HudStyle.rectangle(graphics, x, y, Math.round(width * health), height, mix(LOW_HEALTH, FULL_HEALTH, health));
    }

    /** Part 0 is the first color and 1 the second. Always opaque. */
    static int mix(int first, int second, float part) {
        int mixed = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = first >> shift & 0xFF;
            mixed |= Math.round(from + ((second >> shift & 0xFF) - from) * part) << shift;
        }
        return mixed;
    }

    public static void draw(GuiGraphicsExtractor graphics) {
        List<Teammate> list = teammates;
        if (!isShown() || MapView.isOpen()) {
            return;
        }
        int x = graphics.guiWidth() - CENTER_FROM_RIGHT - WIDTH / 2;
        int height = HEIGHT + (list.size() - 1) * NEXT;
        // Higher up in a small window, so there is always room for two
        int top = Math.min(TOP, graphics.guiHeight() - HEIGHT - NEXT - FRAME);
        snowrain.ui.RavenWidget.TEAM.begin(graphics,x-FRAME,top-FRAME,WIDTH+2*FRAME,HEIGHT+NEXT+2*FRAME);
        try {
            HudStyle.frame(graphics, x, top, WIDTH, height);
            for (int row = 0; row < list.size(); row++) {
                drawAt(graphics, Minecraft.getInstance().font, list.get(row), x, top + row * NEXT);
            }
        } finally { graphics.pose().popMatrix(); }
    }

    private static void drawAt(GuiGraphicsExtractor graphics, Font font, Teammate teammate, int x, int y) {
        boolean playing = teammate.status() == Status.PLAYING;
        String name = !teammate.name().isEmpty() ? teammate.name() : playing ? "Finding teammate..." : "Teammate";
        boolean classKnown = !teammate.classIcon().isEmpty();
        int nameX = x;
        if (classKnown) {
            graphics.text(font, teammate.classIcon(), x, y, teammate.classColor(), true);
            nameX += font.width(teammate.classIcon() + " ");
        }
        graphics.text(font, name, nameX, y, !playing ? GRAY : classKnown ? teammate.classColor() : TEXT, true);
        int row = y + NAME_HEIGHT;
        // Gray until it is certain which arrow is theirs
        graphics.text(font, MAP_SYMBOL, x, row, playing && SURE[teammate.index()] ? MARKER_COLORS[teammate.index()] : GRAY, true);
        if (!teammate.classIcon().isEmpty()) {
            graphics.text(font, teammate.letter(), x + LETTER_X, row, teammate.classColor(), true);
        }
        if (!playing) {
            String status = switch (teammate.status()) {
                case DEAD -> "Dead";
                case ESCAPED -> "Escaped";
                default -> "Left the game";
            };
            graphics.text(font, status, x + BAR_X, row, teammate.status() == Status.DEAD ? RED : teammate.status() == Status.ESCAPED ? GREEN : GRAY, true);
            return;
        }
        drawBar(graphics, x + BAR_X, row + 1, BAR_WIDTH, 6, SHOWN[teammate.index()] / BAR_STEPS);
    }
}
