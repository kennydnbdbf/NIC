package dev.targethealth.client.arena;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Decides when to warn about enemies around a miniboss fight. The server does not send players on the other side of
 * the portal, so "outside" can only be judged just before going in and just after coming out.
 */
final class ArenaWatch {
    record Seen(UUID id, String name, double x, double z) { }
    record Alert(String title, String detail) { }
    private record Memory(Seen who, int tick) { }
    private record Risk(String name, String what, int tick) { }

    static final int SETTLE = 20, ARRIVAL = 60, GONE = 40, RECENT = 600, EXIT_WINDOW = 120;
    static final double DOOR = 40, EXIT = 48;

    private final Map<UUID, Memory> outside = new HashMap<>(), inside = new HashMap<>();
    private final Map<UUID, Risk> risks = new LinkedHashMap<>(); // who may be outside while we are in the arena
    private final Set<UUID> warned = new HashSet<>();
    private final Set<String> dead = new HashSet<>();
    private boolean inArena;
    private int since = -10_000;

    boolean inArena() { return inArena; }

    /** Went through a boss portal at x, z. */
    List<Alert> entered(int tick, double x, double z) {
        inArena = true;
        since = tick;
        inside.clear();
        dead.clear();
        risks.clear();
        List<String> near = new ArrayList<>();
        for (Memory m : outside.values()) {
            if (tick - m.tick > RECENT || Math.hypot(m.who.x - x, m.who.z - z) > DOOR) continue;
            near.add(m.who.name);
            risks.put(m.who.id, new Risk(m.who.name, "near portal", m.tick));
        }
        near.sort(null);
        outside.clear();
        return near.isEmpty() ? List.of() : List.of(new Alert("ENEMY NEAR THE PORTAL", names(near) + " could follow you or wait outside"));
    }

    void returned(int tick) {
        inArena = false;
        since = tick;
        risks.clear();
        warned.clear();
    }

    void reset() {
        inArena = false;
        since = -10_000;
        outside.clear();
        inside.clear();
        risks.clear();
        warned.clear();
        dead.clear();
    }

    void died(String name) {
        dead.add(name);
        risks.values().removeIf(r -> r.name.equals(name));
    }

    /** What we last knew about enemies outside, newest first. Not live: the server hides them from the arena. */
    List<String> outsideRisk(int tick) {
        return risks.values().stream().sorted((a, b) -> b.tick - a.tick)
                .map(r -> r.name + " " + r.what + " " + ago(tick - r.tick)).toList();
    }

    private static String ago(int ticks) {
        int s = ticks / 20;
        return s < 60 ? s + "s ago" : s / 60 + "m " + s % 60 + "s ago";
    }

    /** Living enemies in view right now; self is our own position. */
    List<Alert> update(int tick, List<Seen> enemies, double selfX, double selfZ) {
        List<Alert> alerts = new ArrayList<>();
        int age = tick - since;
        if (inArena) {
            if (age < SETTLE) return alerts; // still loading, players from outside may linger
            List<String> fresh = new ArrayList<>();
            for (Seen s : enemies) {
                risks.remove(s.id); // in here, so not outside
                if (inside.put(s.id, new Memory(s, tick)) == null) fresh.add(s.name);
            }
            if (!fresh.isEmpty()) alerts.add(age <= ARRIVAL
                    ? new Alert("ENEMY IN THE ARENA", names(fresh) + (fresh.size() == 1 ? " is" : " are") + " already here")
                    : new Alert("ENEMY JOINED", names(fresh) + " came through the portal"));
            List<String> left = new ArrayList<>();
            inside.values().removeIf(m -> {
                if (tick - m.tick <= GONE) return false;
                if (!dead.contains(m.who.name)) {
                    left.add(m.who.name);
                    risks.put(m.who.id, new Risk(m.who.name, "left arena", m.tick));
                }
                return true;
            });
            if (!left.isEmpty()) alerts.add(new Alert("ENEMY LEFT", names(left) + " may be waiting outside"));
            return alerts;
        }
        for (Seen s : enemies) outside.put(s.id, new Memory(s, tick));
        outside.values().removeIf(m -> tick - m.tick > RECENT);
        if (age >= SETTLE / 2 && age <= EXIT_WINDOW) {
            List<String> close = new ArrayList<>();
            for (Seen s : enemies) {
                double d = Math.hypot(s.x - selfX, s.z - selfZ);
                if (d <= EXIT && warned.add(s.id)) close.add(s.name + " " + Math.round(d) + "m");
            }
            if (!close.isEmpty()) alerts.add(new Alert("AMBUSH WARNING", names(close) + " by the portal"));
        }
        return alerts;
    }

    private static String names(List<String> names) {
        return String.join(", ", names);
    }
}
