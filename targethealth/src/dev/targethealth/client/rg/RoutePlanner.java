// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import dev.targethealth.client.rg.MapPicture.Door;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Finds the way to the room you clicked on the map, through as few doors as possible. Closed doors count like open
 * ones. If two ways have as many doors, the shorter one wins. It never goes through a room you blocked.
 *
 * Only Ravengard's map picture and your own position are used. You still do all the walking yourself.
 */
public final class RoutePlanner {
    /** The first part of the line starts at your feet, so it is looked up again this often. */
    private static final int UPDATE_TICKS = 5;

    /** What the map has to show. Compared with the last one to see if it changed. */
    record Selection(int target, Set<Integer> blocked, List<Door> doors, List<Integer> line) {
    }

    /** A place on the map, in blocks. */
    public record Spot(double x, double z) {
    }

    /** Going through a door into a room, and the step before it. Length is in blocks. */
    private record Step(Door door, int room, int doors, double length, Step before) {
    }

    /** The room you clicked or that routeTo picked, or 0. */
    private static int target;
    /** Where in it to go: the middle, or the exact place given to routeTo. Null without a target. */
    private static Spot spot;
    /** What routeTo is for, or null if you clicked the room yourself. */
    private static String label;
    private static final Set<Integer> BLOCKED = new HashSet<>();
    /** The doors to go through, in order. Null if there is no way. */
    private static List<Door> doors = List.of();
    /** The way as the numbers of the map pixels at its corners, starting at you. */
    private static List<Integer> line = List.of();
    /** From the first door to the end. This part only changes with the route. */
    private static List<Integer> lineAfterFirstDoor = List.of();
    private static int startRoom;
    private static int ticks;

    private RoutePlanner() {
    }

    public static void clear() {
        forgetTarget();
        BLOCKED.clear();
        doors = List.of();
        line = List.of();
        lineAfterFirstDoor = List.of();
    }

    private static void forgetTarget() {
        target = 0;
        spot = null;
        label = null;
    }

    public static void tick(Minecraft client) {
        MapPicture map = MapPicture.current();
        if (map == null || client.player == null || target == 0) {
            return;
        }
        int here = map.wholeRoom(Waypoints.room());
        if (here == target) {
            // A route that chat started must not undo the rooms you avoid
            Set<Integer> avoided = isAuto() ? Set.copyOf(BLOCKED) : Set.of();
            clear();
            BLOCKED.addAll(avoided);
        } else if (here != startRoom) {
            // The next door on the way, or you went somewhere else
            update(client, map);
        } else if (++ticks % UPDATE_TICKS == 0) {
            updateLine(client, map);
        }
    }

    /** Clicking the same room again ends the route. */
    public static void select(Minecraft client, MapPicture map, int room) {
        room = map.wholeRoom(room);
        if (room == 0 || room == map.wholeRoom(Waypoints.room())) {
            return;
        }
        if (room == target && !isAuto()) {
            clear();
            return;
        }
        BLOCKED.remove(room);
        target = room;
        spot = middleSpot(map, room);
        label = null;
        update(client, map);
    }

    /**
     * Routes to an exact place, also if its room is the target already. The room is allowed again if you blocked it. False
     * if there is no room, you are already in it or no way leads there. Then everything stays as it was.
     */
    public static boolean routeTo(Minecraft client, MapPicture map, double x, double z, String name) {
        int room = map.wholeRoomAt(x, z);
        int here = map.wholeRoom(Waypoints.room());
        if (client.player == null || room == 0 || room == here) {
            return false;
        }
        Set<Integer> blocked = new HashSet<>(BLOCKED);
        blocked.remove(room);
        Vec3 feet = MapView.viewer(client);
        if (find(map, here, feet.x, feet.z, room, blocked) == null) {
            return false;
        }
        BLOCKED.remove(room);
        target = room;
        spot = new Spot(x, z);
        label = name;
        update(client, map);
        return true;
    }

    /** Whether the target came from routeTo, not from a click. */
    public static boolean isAuto() {
        return label != null;
    }

    /** What to call the target. */
    public static String label() {
        return label == null ? "Target room" : label;
    }

    /** Blocks a room, or allows it again. */
    public static void block(Minecraft client, MapPicture map, int room) {
        room = map.wholeRoom(room);
        if (room == 0) {
            return;
        }
        if (!BLOCKED.remove(room)) {
            BLOCKED.add(room);
            if (room == target) {
                forgetTarget();
            }
        }
        update(client, map);
    }

    static Selection selection() {
        return new Selection(target, Set.copyOf(BLOCKED), doors == null ? List.of() : List.copyOf(doors), line);
    }

    public static boolean hasTarget() {
        return target != 0;
    }

    public static boolean hasBlocked() {
        return !BLOCKED.isEmpty();
    }

    public static boolean isPossible() {
        return doors != null;
    }

    /** The door of your room to go through now, or null. */
    public static Door nextDoor() {
        return doors == null || doors.isEmpty() ? null : doors.getFirst();
    }

    /** The middle of the room you clicked, the exact place given to routeTo, or null. */
    public static Spot targetSpot() {
        return MapPicture.current() == null ? null : spot;
    }

    private static Spot middleSpot(MapPicture map, int room) {
        if (map.isMiddle(room)) {
            return new Spot(0, 0);
        }
        int middle = MapPaths.middleOf(map, room);
        return new Spot(map.worldX(middle % MapPicture.SIZE), map.worldZ(middle / MapPicture.SIZE));
    }

    private static void update(Minecraft client, MapPicture map) {
        startRoom = map.wholeRoom(Waypoints.room());
        Vec3 feet = MapView.viewer(client);
        doors = target == 0 ? List.of() : find(map, startRoom, feet.x, feet.z, target, BLOCKED);
        lineAfterFirstDoor = nextDoor() == null ? List.of() : lineFrom(map, doors, target);
        updateLine(client, map);
    }

    /** Null if there is no way. The room you are in may be blocked, because you are already there. */
    static List<Door> find(MapPicture map, int from, double x, double z, int to, Set<Integer> blocked) {
        PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingInt(Step::doors).thenComparingDouble(Step::length));
        Set<Door> used = new HashSet<>();
        open.add(new Step(null, from, 0, 0, null));
        while (!open.isEmpty()) {
            Step step = open.remove();
            if (step.door() != null && !used.add(step.door())) {
                continue;
            }
            if (step.room() == to) {
                List<Door> way = new ArrayList<>();
                for (Step back = step; back.door() != null; back = back.before()) {
                    way.addFirst(back.door());
                }
                return way;
            }
            double fromX = step.door() == null ? x : step.door().x();
            double fromZ = step.door() == null ? z : step.door().z();
            for (Door door : map.doors) {
                int first = map.wholeRoom(door.firstRoom());
                int second = map.wholeRoom(door.secondRoom());
                int next = first == step.room() ? second : second == step.room() ? first : 0;
                // The same room on both sides is a gate of the stronghold
                if (next != 0 && first != second && !used.contains(door) && !blocked.contains(next)) {
                    open.add(new Step(door, next, step.doors() + 1,
                            step.length() + Math.hypot(door.x() - fromX, door.z() - fromZ), step));
                }
            }
        }
        return null;
    }

    /** Around the walls in your room, to the first door. */
    private static void updateLine(Minecraft client, MapPicture map) {
        Vec3 feet = MapView.viewer(client);
        int you = map.blockAt(feet.x, feet.z);
        if (nextDoor() == null || you < 0) {
            line = lineAfterFirstDoor;
            return;
        }
        int room = Waypoints.room();
        int inside = MapPaths.closest(map, room, you % MapPicture.SIZE, you / MapPicture.SIZE, 8);
        List<Integer> all = new ArrayList<>(List.of(you));
        all.addAll(MapPaths.corners(map, room, inside, MapPaths.beside(map, nextDoor(), room)));
        all.addAll(lineAfterFirstDoor);
        line = all;
    }

    private static List<Integer> lineFrom(MapPicture map, List<Door> doors, int to) {
        List<Integer> all = new ArrayList<>();
        int room = map.wholeRoom(Waypoints.room());
        for (int index = 0; index < doors.size(); index++) {
            Door door = doors.get(index);
            all.add((door.top() + door.height() / 2) * MapPicture.SIZE + door.left() + door.width() / 2);
            room = map.wholeRoom(door.firstRoom()) == room ? map.wholeRoom(door.secondRoom()) : map.wholeRoom(door.firstRoom());
            boolean last = index == doors.size() - 1;
            int start = MapPaths.beside(map, door, room);
            if (last && map.isMiddle(to) && (label == null || map.roomAt(spot.x(), spot.z()) != to)) {
                // Straight to the center, as if the stronghold had no walls
                all.addAll(List.of(start, map.blockAt(spot.x(), spot.z())));
            } else {
                all.addAll(MapPaths.corners(map, room, start, last ? endIn(map, to) : MapPaths.beside(map, doors.get(index + 1), room)));
            }
        }
        return all;
    }

    /** The block of the target room where the line ends. */
    private static int endIn(MapPicture map, int room) {
        int block = map.blockAt(spot.x(), spot.z());
        return block < 0 ? MapPaths.middleOf(map, room) : MapPaths.closest(map, room, block % MapPicture.SIZE, block / MapPicture.SIZE, 8);
    }
}
