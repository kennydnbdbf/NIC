// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import dev.targethealth.client.rg.MapPicture.Door;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Finds the way through a room, around its walls. RoutePlanner puts these together to a route.
 */
final class MapPaths {
    private static final int SIZE = MapPicture.SIZE;
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private MapPaths() {
    }

    /** The block of a room that is closest to a place, looking in bigger and bigger squares around it. */
    static int closest(MapPicture map, int room, int x, int y, int furthest) {
        for (int distance = 0; distance <= furthest; distance++) {
            int found = -1;
            double shortest = Double.MAX_VALUE;
            for (int offsetY = -distance; offsetY <= distance; offsetY++) {
                for (int offsetX = -distance; offsetX <= distance; offsetX++) {
                    boolean onEdge = Math.max(Math.abs(offsetX), Math.abs(offsetY)) == distance;
                    if (onEdge && map.roomOf(x + offsetX, y + offsetY) == room && Math.hypot(offsetX, offsetY) < shortest) {
                        shortest = Math.hypot(offsetX, offsetY);
                        found = (y + offsetY) * SIZE + x + offsetX;
                    }
                }
            }
            if (found >= 0) {
                return found;
            }
        }
        return y * SIZE + x;
    }

    /** The block of a room right next to one of its doors. */
    static int beside(MapPicture map, Door door, int room) {
        return closest(map, room, door.left() + door.width() / 2, door.top() + door.height() / 2, 8);
    }

    /** The block of a room that is closest to its middle. */
    static int middleOf(MapPicture map, int room) {
        long sumX = 0;
        long sumY = 0;
        int count = 0;
        for (int block = 0; block < SIZE * SIZE; block++) {
            if (map.roomOf(block % SIZE, block / SIZE) == room) {
                sumX += block % SIZE;
                sumY += block / SIZE;
                count++;
            }
        }
        return count == 0 ? 0 : closest(map, room, (int) (sumX / count), (int) (sumY / count), SIZE);
    }

    /** The way between two blocks of a room as straight lines around the walls: the start, each corner and the end. */
    static List<Integer> corners(MapPicture map, int room, int from, int to) {
        // Searched from the end, so that walking back starts at the beginning
        HashMap<Integer, Integer> cameFrom = search(map, room, to);
        if (!cameFrom.containsKey(from)) {
            return List.of(from, to);
        }
        return corners(map, room, wayBack(cameFrom, from, to));
    }

    private static List<Integer> wayBack(HashMap<Integer, Integer> cameFrom, int from, int start) {
        List<Integer> way = new ArrayList<>(List.of(from));
        while (way.getLast().intValue() != start) {
            way.add(cameFrom.get(way.getLast()));
        }
        return way;
    }

    /** Spreads out from the start through the whole room. Holds the block before each block. */
    private static HashMap<Integer, Integer> search(MapPicture map, int room, int start) {
        HashMap<Integer, Integer> cameFrom = new HashMap<Integer, Integer>();
        ArrayDeque<Integer> open = new ArrayDeque<>();
        open.add(start);
        cameFrom.put(start, start);
        while (!open.isEmpty()) {
            int block = open.remove();
            for (int[] step : STEPS) {
                int x = block % SIZE + step[0];
                int y = block / SIZE + step[1];
                // Not diagonally past the corner of a wall
                if (map.roomOf(x, y) == room && map.roomOf(x, block / SIZE) == room && map.roomOf(block % SIZE, y) == room
                        && cameFrom.putIfAbsent(y * SIZE + x, block) == null) {
                    open.add(y * SIZE + x);
                }
            }
        }
        return cameFrom;
    }

    /** Leaves out corners that aren't needed, so the lines are straight wherever nothing is in the way. */
    private static List<Integer> corners(MapPicture map, int room, List<Integer> way) {
        List<Integer> corners = new ArrayList<>(List.of(way.getFirst()));
        int from = 0;
        while (from < way.size() - 1) {
            int to = way.size() - 1;
            while (to > from + 1 && !isClear(map, room, way.get(from), way.get(to))) {
                to--;
            }
            corners.add(way.get(to));
            from = to;
        }
        return corners;
    }

    private static boolean isClear(MapPicture map, int room, int from, int to) {
        for (int block : blocksBetween(from, to)) {
            if (map.roomOf(block % SIZE, block / SIZE) != room) {
                return false;
            }
        }
        return true;
    }

    static int[] blocksBetween(int from, int to) {
        int distanceX = to % SIZE - from % SIZE;
        int distanceY = to / SIZE - from / SIZE;
        int steps = Math.max(Math.abs(distanceX), Math.abs(distanceY));
        int[] blocks = new int[steps + 1];
        for (int step = 0; step <= steps; step++) {
            float part = steps == 0 ? 0 : (float) step / steps;
            blocks[step] = (from / SIZE + Math.round(distanceY * part)) * SIZE + from % SIZE + Math.round(distanceX * part);
        }
        return blocks;
    }
}
