// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import dev.targethealth.client.rg.MapPicture.Door;
import dev.targethealth.client.Extras;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Markers in the world: the end of your route, and the doors of the room you are in.
 *
 * The places of doors come from Ravengard's map picture. Whether a door is open is only looked up for the room you are
 * in. The doors of other rooms are never checked.
 */
public final class Waypoints {
    private static final String DOOR_MODEL = "item/gameplay/doors/door";
    /** The parts of a door are this close to its middle. */
    private static final double SAME_DOOR_BLOCKS = 2.5;
    /** From the middle to the floor and to the top. Every door is 3 blocks high and 2 wide. */
    private static final double DOOR_ABOVE_FLOOR = 1.5;
    private static final double DOOR_HALF_WIDTH = 1;
    private static final float FRAME_WIDTH = 4;
    private static final int SEARCH_BLOCKS = 6;
    /** How many times in a row, 4 times a second, a door must look the same. More if the door itself is too far to be loaded. */
    private static final int SURE = 3;
    private static final int SURE_AGAIN = 2;
    private static final int SURE_FAR = 8;
    /** Right at a door, its marker would only be in the way. */
    private static final double HIDE_BLOCKS = 2.5;
    private static final double ABOVE_FEET = 2;
    private static final int NEXT_DOOR_COLOR = 0xFFFF961E;

    /** Whether each door of your room is open. Missing until it is certain, because the blocks of a door can arrive late. */
    static final Map<Door, Boolean> OPEN = new HashMap<>();
    /** The middle of each door, once it was loaded. Some rooms on ruins are higher or lower than others. */
    private static final Map<Door, Double> HEIGHTS = new HashMap<>();
    /** What a door looked like, and how many times in a row. */
    private record Reading(boolean open, int times) {
    }

    private static final Map<Door, Reading> READINGS = new HashMap<>();
    private static List<Door> doors = List.of();
    private static int room;
    private static int ticks;

    private Waypoints() {
    }

    public static void onJoin() {
        OPEN.clear();
        HEIGHTS.clear();
        READINGS.clear();
        doors = List.of();
        room = 0;
    }

    public static void tick(Minecraft client) {
        MapPicture map = MapView.isAvailable() ? MapPicture.current() : null;
        if (map == null || client.player == null || client.level == null) {
            doors = List.of();
            return;
        }
        drawNextDoorFrame(client);
        if (++ticks % 5 != 0) {
            return;
        }
        // While you watch someone, only the map is sure to be at the right place
        double[] place = MapView.minimapMiddle(client);
        Vec3 viewer = MapView.viewer(client);
        int now = MapView.isSpectating(client) ? map.roomAt(place[0], place[1]) : map.roomAt(viewer.x, viewer.z);
        // In a doorway you are still in the room you came from
        if (now != 0) {
            room = now;
        }
        List<Door> before = doors;
        doors = map.doorsOf(room).stream().filter(door -> !door.isStronghold()).toList();
        // Someone may have used them since you were here, so they are unknown until they have been looked at again
        doors.stream().filter(door -> !before.contains(door)).forEach(door -> {
            OPEN.remove(door);
            READINGS.remove(door);
        });
        if (Extras.doorMarkers || RoutePlanner.hasTarget()) {
            lookAtDoors(client);
        }
    }

    public static boolean isInYourRoom(Entity entity) {
        MapPicture map = MapView.isAvailable() ? MapPicture.current() : null;
        return map != null && room != 0 && map.roomAt(entity.getX(), entity.getZ()) == room;
    }

    /** The room you are in, or the last one while you stand in a doorway. */
    public static int room() {
        return room;
    }

    /** The 4 corners of the opening of the next door on your route, or null. */
    static List<Vec3> nextDoorFrame(Minecraft client) {
        Door next = RoutePlanner.nextDoor();
        if (next == null || !doors.contains(next) || MapView.isSpectating(client)) {
            return null;
        }
        Double middle = HEIGHTS.containsKey(next) ? HEIGHTS.get(next) : findDoorway(client, next);
        if (middle == null) {
            return null;
        }
        Vec3 aside = next.width() > next.height() ? new Vec3(DOOR_HALF_WIDTH, 0, 0) : new Vec3(0, 0, DOOR_HALF_WIDTH);
        Vec3 bottom = new Vec3(next.x(), middle - DOOR_ABOVE_FLOOR, next.z());
        Vec3 top = new Vec3(next.x(), middle + DOOR_ABOVE_FLOOR, next.z());
        return List.of(bottom.subtract(aside), bottom.add(aside), top.add(aside), top.subtract(aside));
    }

    /** A plain rectangle, also visible through the walls of your room. Minecraft draws these lines until the next tick. */
    private static void drawNextDoorFrame(Minecraft client) {
        List<Vec3> corners = Extras.graphics && Extras.routeMarkers ? nextDoorFrame(client) : null;
        if (corners != null) {
            for (int corner = 0; corner < corners.size(); corner++) {
                Gizmos.line(corners.get(corner), corners.get((corner + 1) % corners.size()), NEXT_DOOR_COLOR, FRAME_WIDTH).setAlwaysOnTop();
            }
        }
    }

    /** The doors of the room you are in. */
    public static List<Door> doors() {
        return doors;
    }

    private static void lookAtDoors(Minecraft client) {
        Set<Door> loaded = new HashSet<>();
        for (Entity entity : client.level.entitiesForRendering()) {
            String model = Models.of(entity);
            if (model != null && model.startsWith(DOOR_MODEL)) {
                for (Door door : doors) {
                    if (Math.hypot(entity.getX() - door.x(), entity.getZ() - door.z()) < SAME_DOOR_BLOCKS) {
                        HEIGHTS.put(door, entity.getY());
                        loaded.add(door);
                    }
                }
            }
        }
        for (Door door : doors) {
            Double height = HEIGHTS.containsKey(door) ? HEIGHTS.get(door) : findDoorway(client, door);
            // Doors that aren't loaded yet would look open
            if (height == null || !client.level.hasChunkAt(BlockPos.containing(door.x(), height, door.z()))) {
                READINGS.remove(door);
                OPEN.remove(door);
                continue;
            }
            boolean open = isOpen(client, new Vec3(door.x(), height, door.z()));
            Reading before = READINGS.get(door);
            int times = before != null && before.open() == open ? before.times() + 1 : 1;
            READINGS.put(door, new Reading(open, times));
            // The blocks of a closed door far away can arrive much later than the rest, which looks like an open door. So only
            // believe it if the door itself is loaded, or if it was closed before
            if (open && !loaded.contains(door) && !OPEN.containsKey(door)) {
                continue;
            }
            int needed = !loaded.contains(door) ? SURE_FAR : OPEN.containsKey(door) ? SURE_AGAIN : SURE;
            if (times >= needed) {
                OPEN.put(door, open);
            }
        }
    }

    /**
     * Doors far away aren't loaded, but their blocks are. Looks for a floor with 2 free or invisible blocks above it, at the
     * height closest to where it should be. Null if there is none.
     */
    private static Double findDoorway(Minecraft client, Door door) {
        double expected = heightOf(door, client);
        Double found = null;
        for (int floor = (int) expected - SEARCH_BLOCKS; floor <= expected + SEARCH_BLOCKS; floor++) {
            double middle = floor + 1 + DOOR_ABOVE_FLOOR;
            if (isDoorway(client, door, floor) && (found == null || Math.abs(middle - expected) < Math.abs(found - expected))) {
                found = middle;
            }
        }
        return found;
    }

    private static boolean isDoorway(Minecraft client, Door door, int floor) {
        BlockPos block = BlockPos.containing(door.x(), floor, door.z());
        return !isFree(client, block) && isFree(client, block.above()) && isFree(client, block.above(2));
    }

    /** Closed doors are made of barriers, which are solid but invisible. */
    private static boolean isFree(Minecraft client, BlockPos block) {
        BlockState state = client.level.getBlockState(block);
        return state.is(Blocks.BARRIER) || state.getCollisionShape(client.level, block).isEmpty();
    }

    /** Where the door is, or where it should be: nearly always as high as others in the same room. */
    private static double heightOf(Door door, Minecraft client) {
        Double known = HEIGHTS.get(door);
        if (known != null) {
            return known;
        }
        return doors.stream().filter(HEIGHTS::containsKey).min(Comparator.comparingDouble(other -> Math.hypot(other.x() - door.x(), other.z() - door.z())))
                .map(HEIGHTS::get).orElse(Math.floor(MapView.viewer(client).y) + DOOR_ABOVE_FLOOR);
    }

    /** A closed door has invisible solid blocks in the doorway. Ravengard removes them when anyone opens it. */
    private static boolean isOpen(Minecraft client, Vec3 middle) {
        for (double side : new double[]{-0.3, 0.3}) {
            BlockPos block = BlockPos.containing(middle.add(side, 0, side));
            if (!client.level.getBlockState(block).getCollisionShape(client.level, block).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** The markers in the world. */
    public static void draw(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!Extras.graphics || client.player == null || !MapView.isAvailable() || MapView.isOpen()) {
            return;
        }
        Vec3 feet = MapView.viewer(client);
        RoutePlanner.Spot target = RoutePlanner.targetSpot();
        if (Extras.doorMarkers || RoutePlanner.hasTarget()) {
            for (Door door : doors) {
                boolean isNext = door.equals(RoutePlanner.nextDoor());
                if (isNext ? !Extras.routeMarkers : !Extras.doorMarkers) {
                    continue;
                }
                double distance = Math.hypot(door.x() - feet.x, door.z() - feet.z);
                if (distance >= HIDE_BLOCKS) {
                    Boolean open = OPEN.get(door);
                    double y = heightOf(door, client) + 1;
                    String state = open == null ? "Door" : open ? "Open" : "Closed";
                    WorldMarker.draw(graphics, new Vec3(door.x(), y, door.z()), isNext ? "▼" : "◆", isNext ? NEXT_DOOR_COLOR : door.color(),
                            isNext ? new String[]{"Next door", state} : new String[]{state});
                }
            }
        }
        if (target != null && Extras.routeMarkers) {
            WorldMarker.draw(graphics, new Vec3(target.x(), feet.y + ABOVE_FEET, target.z()), "✦", MapPainter.ROUTE_COLOR,
                    RoutePlanner.label(), meters(target.x(), target.z(), feet));
        }
    }

    private static String meters(double x, double z, Vec3 from) {
        return Math.round(Math.hypot(x - from.x, z - from.z)) + "m";
    }
}
