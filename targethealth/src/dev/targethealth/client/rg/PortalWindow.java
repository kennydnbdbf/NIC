// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import dev.targethealth.client.rg.PortalTracker.Type;

import java.util.ArrayList;
import java.util.List;

/**
 * Works out when portals can spawn, and which of the 3 have. TimerPanel shows it.
 *
 * In the recorded waves, portals only spawned while the zone stood still between two moves, and there were always 3 of them.
 * Only the last wave sometimes has fewer, or none.
 */
public final class PortalWindow {
    /** Seconds since the game started. */
    public record Window(int start, int end) {
    }

    /**
     * Whether portals can spawn right now, and those that did. The types stay until the zone moves again. The wave counts
     * from 1. Without open portals it is the next one, or the last one if it is over.
     */
    public record Status(int wave, boolean open, boolean over, List<Type> seen) {
    }

    static final List<Window> WINDOWS = List.of(new Window(360, 480), new Window(600, 720), new Window(840, 870), new Window(897, 919));
    /** Solos have the same 4 pauses, but earlier. Each had 3 portals in the recorded game. */
    static final List<Window> SOLO_WINDOWS = List.of(new Window(240, 360), new Window(420, 540), new Window(600, 630), new Window(656, 679));
    public static final int PORTALS = 3;
    /** The message can come a moment before or after the window. */
    private static final int MARGIN_SECONDS = 3;

    private PortalWindow() {
    }

    /** After the last wave, it says which of its portals came. */
    public static Status statusAt(float now, List<Float> spawnTimes, List<Type> types) {
        List<Window> windows = TeammatePanel.isSolo() ? SOLO_WINDOWS : WINDOWS;
        int wave = 0;
        for (Window window : windows) {
            wave++;
            if (now >= window.end()) {
                continue;
            }
            if (now < window.start()) {
                return new Status(wave, false, false, List.of());
            }
            return new Status(wave, true, false, spawnedIn(window, spawnTimes, types));
        }
        return new Status(wave, false, true, spawnedIn(windows.getLast(), spawnTimes, types));
    }

    private static List<Type> spawnedIn(Window window, List<Float> spawnTimes, List<Type> types) {
        List<Type> spawned = new ArrayList<>();
        for (int index = 0; index < types.size() && spawned.size() < PORTALS; index++) {
            if (spawnTimes.get(index) > window.start() - MARGIN_SECONDS) {
                spawned.add(types.get(index));
            }
        }
        return spawned;
    }

    /** Null if the time of the game isn't known. */
    public static Status status() {
        if (!ZoneTimer.isRunning()) {
            return null;
        }
        float now = ZoneTimer.seconds();
        long millis = System.currentTimeMillis();
        List<Float> times = new ArrayList<>();
        List<Type> types = new ArrayList<>();
        for (PortalTracker.Portal portal : PortalTracker.portals()) {
            times.add(now - (millis - portal.spawnedAt()) / 1000F);
            types.add(portal.type());
        }
        return statusAt(now, times, types);
    }
}
