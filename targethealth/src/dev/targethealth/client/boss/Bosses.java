package dev.targethealth.client.boss;

import java.util.List;

/** Miniboss places that are the same in every match, and which boss a killer named in chat belongs to. */
final class Bosses {
    /** Sightings of the same boss within this many blocks count as this place, not a new one. */
    record Place(String map, String name, double x, double y, double z, boolean portal, double reach) { }

    private static final double ROOM = 50;
    /** From the middle of the map to the edge of the round room, where several minibosses walk around. */
    private static final double MIDDLE = 60;

    static final List<Place> FIXED = List.of(
            new Place(BossSpots.CRYPT, "Priest", -68, 64, -69, false, ROOM),
            new Place(BossSpots.CRYPT, "Iron Core", 71.5, 66, -73.5, false, ROOM),
            new Place(BossSpots.CRYPT, "Jailer", 69, 64, 69, false, ROOM),
            new Place(BossSpots.CRYPT, "Bookkeeper", -67, 64, 75, false, ROOM),
            new Place(BossSpots.CRYPT, "Cursed Knight", -15.5, 64, 17.5, true, 20),
            new Place(BossSpots.CRYPT, "Wraith", 17.5, 64, -15.5, true, 20),
            new Place(BossSpots.CRYPT, "Guardian", 3, 62.4, -28, false, MIDDLE),
            new Place(BossSpots.RUINS, "Goblin Demon", 97, 142, -3, false, ROOM),
            new Place(BossSpots.RUINS, "Killer Plant", -95.5, 144.6, 2.5, false, ROOM),
            new Place(BossSpots.RUINS, "Bandits", -1.5, 142.7, -107.5, false, ROOM),
            new Place(BossSpots.RUINS, "Hobgoblin", 72.5, 145.6, 70.5, false, 30),
            new Place(BossSpots.RUINS, "Hobgoblin", 0.5, 140.6, -27.5, false, MIDDLE),
            new Place(BossSpots.RUINS, "Skeletree", -14.5, 142, -14.5, true, 20),
            new Place(BossSpots.RUINS, "Goblin Chief", 16.5, 142, 16.5, true, 20));

    private Bosses() { }

    /** Whether something seen there is this boss at its usual place. Portals can still have a guessed name. */
    static boolean covers(Place p, String map, String name, boolean portal, double x, double z) {
        if (!p.map.equals(map) || p.portal != portal || !portal && !p.name.equals(name)) return false;
        return p.reach == MIDDLE ? Math.hypot(x, z) <= MIDDLE : Math.hypot(x - p.x, z - p.z) <= p.reach;
    }

    /** The miniboss behind a killer's name in chat, or null for ordinary mobs and players. */
    static String ofKiller(String killer) {
        return switch (killer) {
            case "Hobgoblin", "Goblin Demon", "Goblin Chief", "Killer Plant", "Skeletree", "Bandits",
                    "Priest", "Jailer", "Bookkeeper", "Iron Core", "Guardian", "Cursed Knight", "Wraith" -> killer;
            case "Killer Plant Root" -> "Killer Plant";
            case "Skeletree Minion" -> "Skeletree";
            case "Bookkeeper Minion", "Book Keeper", "Book Keeper Minion" -> "Bookkeeper";
            case "Wraith Minion" -> "Wraith";
            case "Priest Duplicate", "Priest Skeleton" -> "Priest";
            case "Shield Bandit", "Mage Bandit", "Axe Bandit" -> "Bandits";
            default -> null;
        };
    }
}
