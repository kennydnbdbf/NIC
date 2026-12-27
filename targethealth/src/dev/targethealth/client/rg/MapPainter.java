// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import dev.targethealth.client.rg.MapPicture.Door;
import dev.targethealth.client.Extras;
import java.util.List;
import java.util.Set;

/**
 * Paints doors, your route and blocked rooms on a see-through picture, one pixel for each block. CustomMap draws it
 * on top of the map. Ravengard's own map picture is never changed.
 */
public final class MapPainter {
    private static final int SIZE = MapPicture.SIZE;
    /** How strong the color inside of a room is. Its edge is solid. */
    private static final int INSIDE_ROOM = 0x48000000;
    private static final int BLACK = 0xFF000000;

    /** Everything that changes how the map looks. It is only painted again if any of this is different. */
    private record Look(MapPicture map, List<Door> doors, RoutePlanner.Selection route) {
    }

    /** The room you clicked and the way there. */
    public static final int ROUTE_COLOR = 0xFFAAFF32;
    /** Rooms you right-clicked, which routes avoid. */
    static final int BLOCKED_COLOR = 0xFFFF3C3C;

    private static Look painted;

    private MapPainter() {
    }

    public static void tick() {
        MapPicture map = MapView.isAvailable() ? MapPicture.current() : null;
        if (map == null) {
            painted = null;
            return;
        }
        RoutePlanner.Selection route = RoutePlanner.selection();
        if (!Extras.routeLine) route = new RoutePlanner.Selection(route.target(), route.blocked(), route.doors(), List.of());
        Look look = new Look(map, Extras.doorMarkers ? Waypoints.doors() : List.of(), route);
        if (!look.equals(painted)) {
            // The minimap doesn't have the blocked rooms, which only matter while you choose a route
            MapTextures.paintOverlay(overlay(map, look.doors(), route),
                    overlay(map, look.doors(), new RoutePlanner.Selection(route.target(), Set.of(), route.doors(), route.line())));
            painted = look;
        }
    }

    /** What to paint on each pixel of the map's picture. 0 leaves it as it is. */
    static int[] overlay(MapPicture map, List<Door> doors, RoutePlanner.Selection route) {
        int[] colors = new int[SIZE * SIZE];
        for (int room : route.blocked()) {
            paintRoom(colors, map.shapeOf(room), BLOCKED_COLOR);
        }
        if (route.target() != 0) {
            paintRoom(colors, map.shapeOf(route.target()), ROUTE_COLOR);
        }
        for (int corner = 1; corner < route.line().size(); corner++) {
            for (int block : MapPaths.blocksBetween(route.line().get(corner - 1), route.line().get(corner))) {
                colors[block] = ROUTE_COLOR;
            }
        }
        for (Door door : doors) {
            boolean wide = door.width() > door.height();
            for (int y = 0; y < door.height(); y++) {
                for (int x = 0; x < door.width(); x++) {
                    // Darker edges, like the original
                    boolean edge = wide ? y == 0 || y == door.height() - 1 : x == 0 || x == door.width() - 1;
                    set(colors, door.left() + x, door.top() + y, edge ? darker(door.color()) : door.color());
                }
            }
        }
        // Last, so that nothing covers them
        for (Door door : route.doors()) {
            paintRouteDoor(colors, door);
        }
        return colors;
    }

    /** Larger than the door itself and with a black edge, so it stands out from the path and the other doors. */
    private static void paintRouteDoor(int[] colors, Door door) {
        for (int y = -2; y < door.height() + 2; y++) {
            for (int x = -2; x < door.width() + 2; x++) {
                boolean edge = x == -2 || y == -2 || x == door.width() + 1 || y == door.height() + 1;
                set(colors, door.left() + x, door.top() + y, edge ? BLACK : ROUTE_COLOR);
            }
        }
    }

    /** A line around the room, and a lighter color inside. */
    private static void paintRoom(int[] colors, boolean[] shape, int color) {
        for (int block = 0; block < shape.length; block++) {
            if (shape[block]) {
                int x = block % SIZE;
                int y = block / SIZE;
                boolean inside = x > 0 && y > 0 && x < SIZE - 1 && y < SIZE - 1
                        && shape[block - 1] && shape[block + 1] && shape[block - SIZE] && shape[block + SIZE];
                colors[block] = inside ? color & 0xFFFFFF | INSIDE_ROOM : color;
            }
        }
    }

    private static void set(int[] colors, int x, int y, int color) {
        if (x >= 0 && y >= 0 && x < SIZE && y < SIZE) {
            colors[y * SIZE + x] = color;
        }
    }

    private static int darker(int color) {
        // Three quarters of the red, green and blue
        return BLACK | (color >> 2 & 0x3F3F3F) * 3;
    }
}
