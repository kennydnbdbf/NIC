// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import dev.targethealth.client.rg.ZoneRecorder.Zone;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Counts down to the zone's next move, and to its end while it moves. TimerPanel shows it.
 *
 * The time since the start is read from Ravengard's own clock below the minimap. The server doesn't send when the zone
 * moves. Those times were measured in recorded games: the first three moves were the same
 * in every game, the later ones were only seen in one.
 */
public final class ZoneTimer {
    /** Seconds since the game started, and the width of the zone after the move. */
    public record Move(int start, int end, int width) {
    }

    public static final int UNKNOWN = -1;
    static final List<Move> MOVES = List.of(new Move(180, 360, 486), new Move(480, 600, 384), new Move(720, 840, 179),
            new Move(870, 896, 76), new Move(919, 942, 51), new Move(957, 972, 0));
    /** From one recorded solo game. The first moves are faster than in trios, and the last three the same but 4 minutes earlier. */
    static final List<Move> SOLO_MOVES = List.of(new Move(180, 240, 486), new Move(360, 420, 384), new Move(540, 600, 179),
            new Move(630, 656, 76), new Move(679, 702, 51), new Move(717, 732, 0));

    /** What to show. Progress goes from 0 to 1. It grows while the zone moves and shrinks while it waits. */
    public record Status(boolean moving, int secondsLeft, float progress) {
    }

    /** Ravengard's hourglass, followed by the time since the game started. */
    private static final Pattern GAME_CLOCK = Pattern.compile("\uE002(\\d{1,2}):(\\d{2})");

    private static final Pattern STARTING = Pattern.compile("The game starts in (\\d+) seconds?!");
    private static int countdownFrom;
    private static int ticks;
    private static int lastClock = UNKNOWN;
    private static int gameStart = UNKNOWN;
    private static Zone next;
    private static boolean inGame;

    private ZoneTimer() {
    }

    public static void onJoin() {
        gameStart = UNKNOWN;
        countdownFrom = 0;
        lastClock = UNKNOWN;
        next = null;
        inGame = false;
    }

    public static void onMessage(String text) {
        Matcher starting = STARTING.matcher(text.replaceAll("§.", "").strip());
        if (starting.matches()) {
            int seconds = Integer.parseInt(starting.group(1));
            if (gameStart == UNKNOWN || seconds > countdownFrom) {
                countdownFrom = seconds;
            }
            gameStart = ticks + seconds * 20;
        }
    }

    public static void tick(Minecraft client) {
        ticks++;
        Zone newNext = PortalMarkers.isMap(TabScreen.header) ? ZoneRecorder.find(TabScreen.header, ZoneRecorder.NEXT, client.font) : null;
        // Other Hypixel games also say "The game starts in 1 second!", but only Ravengard has a zone
        inGame = newNext != null;
        if (gameStart == UNKNOWN && next != null && newNext != null && newNext.size() != next.size()) {
            startFromZone(newNext.size());
        }
        next = newNext;
        if (inGame) {
            readClock(client);
        }
    }

    private static void readClock(Minecraft client) {
        for (Component line : PortalMarkers.sidebarLines(client)) {
            Matcher clock = GAME_CLOCK.matcher(line.getString());
            if (clock.find()) {
                int seconds = Integer.parseInt(clock.group(1)) * 60 + Integer.parseInt(clock.group(2));
                // The moment it goes up by one is exactly a whole second, so nothing is lost to rounding
                if (seconds == lastClock + 1 && lastClock != UNKNOWN) {
                    gameStart = ticks - seconds * 20;
                }
                lastClock = seconds;
                return;
            }
        }
    }

    public static boolean isRunning() {
        return inGame && gameStart != UNKNOWN;
    }

    /** Seconds since the game started. */
    public static float seconds() {
        return (ticks - gameStart) / 20F;
    }

    /** If you missed the start, the time is still known at the end of each move, when the map shows the next zone. */
    private static void startFromZone(int nextWidth) {
        List<Move> moves = moves();
        for (int index = 1; index < moves.size(); index++) {
            if (Math.abs(moves.get(index).width() - nextWidth) <= 2) {
                gameStart = ticks - moves.get(index - 1).end() * 20;
            }
        }
    }

    private static List<Move> moves() {
        return TeammatePanel.isSolo() ? SOLO_MOVES : MOVES;
    }

    /** Null if the zone won't move anymore, or its times aren't known. */
    public static Status status() {
        return !isRunning() ? null : statusAt(seconds());
    }

    public static Status statusAt(float now) {
        int stillSince = 0;
        for (Move move : moves()) {
            if (now < move.start()) {
                float left = move.start() - now;
                return new Status(false, (int) Math.ceil(left), Math.min(left / (move.start() - stillSince), 1));
            }
            if (now < move.end()) {
                return new Status(true, (int) Math.ceil(move.end() - now), (now - move.start()) / (move.end() - move.start()));
            }
            stillSince = move.end();
        }
        return null;
    }

    /** Whether the zone is on its last move, which leaves nothing of it. */
    public static boolean isClosing() {
        return isRunning() && seconds() >= moves().getLast().start();
    }

    /** While everyone waits in the room they start in. */
    public static boolean isBeforeRound() {
        return isWaiting() || gameStart != UNKNOWN && seconds() < 0;
    }

    /** The countdown before the game, or null once it has started. */
    public static Status beforeStart() {
        // The map may not have a zone yet
        if (gameStart == UNKNOWN || seconds() >= 0) {
            return null;
        }
        int left = (int) Math.ceil(-seconds());
        return new Status(false, left, Math.min((float) left / Math.max(countdownFrom, 1), 1));
    }

    /** Whether you are in a game that hasn't begun, and nobody has said when it will. */
    public static boolean isWaiting() {
        return gameStart == UNKNOWN && lastClock <= 0;
    }
}
