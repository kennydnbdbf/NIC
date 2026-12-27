// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntBinaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Finds the rooms and doors in Ravengard's own map picture, which has one pixel for each block. That picture is in its
 * resource pack and is what the map shows to everyone, so nothing here is hidden information.
 */
public final class MapPicture {
    private static final Logger LOGGER = LoggerFactory.getLogger("targethealth");
    /** The picture goes from -256 to 255 in both directions. */
    static final int SIZE = 512;
    private static final int HALF = SIZE / 2;

    /**
     * The first character of each map in the header, its folder, and how many blocks further east and south things are in
     * the world than in the picture. Measured with the doors of recorded games: 21 of 22 on ruins and all 18 on crypt.
     */
    enum Kind {
        RUINS('\uF25D', "ruins", 0, 1), CRYPT('\uE110', "crypt", 1, 1,
                new MissingDoor(98, 223, false), new MissingDoor(368, 278, true), new MissingDoor(407, 255, false));

        final char firstPiece;
        final String folder;
        final int shiftX;
        final int shiftZ;

        final MissingDoor[] missingDoors;

        Kind(char firstPiece, String folder, int shiftX, int shiftZ, MissingDoor... missingDoors) {
            this.firstPiece = firstPiece;
            this.folder = folder;
            this.shiftX = shiftX;
            this.shiftZ = shiftZ;
            this.missingDoors = missingDoors;
        }
    }

    /**
     * A door that Ravengard's picture shows as a wall, found by comparing it with the doors of recorded games. This is its
     * left top pixel. Wide ones go from left to right.
     */
    record MissingDoor(int left, int top, boolean wide) {
    }

    /** One piece of the picture for each map. The color of this character says where the minimap is. */
    static final String FIRST_PIECES = "" + Kind.RUINS.firstPiece + Kind.CRYPT.firstPiece;
    static final int PIECE_SIZE = 256;
    /** The 4 gates of the stronghold in the middle of ruins are this close to the center. Crypt has no doors there. */
    private static final double STRONGHOLD_BLOCKS = 12;
    /** This far north of the center is the round room around it, on both maps. It is about 104 blocks wide. */
    private static final int IN_ROUND_ROOM = 30;
    /** Gaps in a room up to twice as wide as this are colored too. */
    private static final int GAP = 2;

    private static final Set<Integer> WALLS = Set.of(0x434356, 0x38384B, 0x3D3D50);
    private static final int DOOR_EDGE = 0xFFBD6600;
    private static final int DOOR_MIDDLE = 0xFFFFCE47;
    private static final Set<Integer> DOORS = Set.of(0xBD6600, 0xFFD83D, 0xFFCE47);
    /** The pieces around a door in the wall. */
    private static final int DOOR_REACH = 4;
    /** Someone in a doorway or on a pillar still counts as in the room this close by. */
    private static final int ROOM_REACH = 3;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Easy to tell apart, also on the gray map. */
    private static final int[] COLORS = {0xFFFF5555, 0xFF55FF55, 0xFF5599FF, 0xFFFFE03D, 0xFFFF66E5, 0xFF45F0E8, 0xFFFF9A2E, 0xFFB98CFF};

    /**
     * The middle of a door in world coordinates, its pixels in the picture, and the rooms on both sides. A room is 0 if
     * there is none.
     */
    public record Door(double x, double z, int left, int top, int width, int height, int firstRoom, int secondRoom, int color) {
        public boolean isStronghold() {
            return Math.hypot(x, z) < STRONGHOLD_BLOCKS;
        }
    }

    /** Which room each block belongs to, starting at 1. 0 is a wall or a door. */
    private final int[] rooms;
    final int roomCount;
    final List<Door> doors;

    /** By room. Only the ones that were needed so far. */
    private final Map<Integer, boolean[]> shapes = new HashMap<>();
    /** The whole picture. */
    final int[] pixels;
    final int shiftX;
    final int shiftZ;

    private static Kind currentKind;
    private static MapPicture current;
    private static CompletableFuture<MapPicture> loading;

    private MapPicture(int[] pixels, int[] rooms, int roomCount, List<Door> doors, int shiftX, int shiftZ) {
        this.pixels = pixels;
        this.rooms = rooms;
        this.roomCount = roomCount;
        this.doors = doors;
        this.shiftX = shiftX;
        this.shiftZ = shiftZ;
    }

    /** Null while it loads, in lobbies, and without Ravengard's resource pack. */
    public static MapPicture current() {
        return current;
    }

    private static int waited;

    public static void clear() {
        currentKind = null;
        current = null;
        loading = null;
    }

    /** Loads the picture of the map you are on. That takes a moment, so it happens in the background. */
    public static void tick(Minecraft client) {
        Kind kind = MapView.isAvailable() ? kind(TabScreen.header.getString()) : null;
        if (kind != null && kind != currentKind) {
            currentKind = kind;
            current = null;
            loading = CompletableFuture.supplyAsync(() -> load(client, kind));
        }
        // The resource pack may come later than the map
        if (currentKind != null && current == null && loading == null && ++waited >= 100) {
            waited = 0;
            currentKind = null;
        }
        if (loading != null && loading.isDone()) {
            use(loading.isCompletedExceptionally() ? null : loading.join());
            loading = null;
        }
    }

    static void use(MapPicture picture) {
        current = picture;
        if (picture != null) {
            MapTextures.use(picture);
        }
    }

    private static Kind kind(String header) {
        for (Kind kind : Kind.values()) {
            if (header.indexOf(kind.firstPiece) >= 0) {
                return kind;
            }
        }
        return null;
    }

    /** Reads the 6 pieces and puts them together. */
    private static MapPicture load(Minecraft client, Kind kind) {
        int[] pixels = new int[SIZE * SIZE];
        for (int piece = 0; piece < 6; piece++) {
            Identifier file = Identifier.fromNamespaceAndPath("hypixel_ravengard",
                    "textures/ui/minimap/" + kind.folder + "/" + piece / 3 + "_" + piece % 3 + ".png");
            try (InputStream stream = client.getResourceManager().open(file); NativeImage image = NativeImage.read(stream)) {
                place(image::getPixel, pixels);
            } catch (IOException e) {
                LOGGER.warn("Could not read the map picture {}", file);
                return null;
            }
        }
        return readWith(kind.missingDoors, pixels, kind.shiftX, kind.shiftZ);
    }

    /** Copies one piece to where it belongs. The color of its corner says where that is. */
    static void place(IntBinaryOperator piece, int[] pixels) {
        int corner = piece.applyAsInt(0, 0);
        int left = ((corner >> 4 & 0xF) - 8) * (PIECE_SIZE / 2) - PIECE_SIZE / 2 + HALF;
        // The top and bottom rows only hold such extra data
        int top = ((corner & 0xF) - 8) * (PIECE_SIZE / 2 - 1) - PIECE_SIZE / 2 + HALF;
        for (int y = 1; y < PIECE_SIZE - 1; y++) {
            for (int x = 0; x < PIECE_SIZE; x++) {
                int color = piece.applyAsInt(x, y);
                if (color >>> 24 != 0 && isInside(left + x, top + y)) {
                    pixels[(top + y) * SIZE + left + x] = color;
                }
            }
        }
    }

    static MapPicture readWith(MissingDoor[] missingDoors, int[] pixels, int shiftX, int shiftZ) {
        for (MissingDoor door : missingDoors) {
            if (isMissing(door, pixels)) {
                add(door, pixels);
            }
        }
        return read(pixels, shiftX, shiftZ);
    }

    /**
     * Whether the picture still has only wall here, with floor on both sides. If Ravengard adds the door or changes the
     * map, its own picture is used as it is.
     */
    private static boolean isMissing(MissingDoor door, int[] pixels) {
        int width = door.wide() ? 4 : 3;
        int height = door.wide() ? 3 : 4;
        for (int y = door.top(); y < door.top() + height; y++) {
            for (int x = door.left(); x < door.left() + width; x++) {
                int color = pixels[y * SIZE + x];
                if (color >>> 24 == 0 || !WALLS.contains(color & 0xFFFFFF)) {
                    return false;
                }
            }
        }
        int middleX = door.left() + (width - 1) / 2;
        int middleY = door.top() + (height - 1) / 2;
        return door.wide() ? hasFloor(pixels, middleX, door.top(), 0, -1) && hasFloor(pixels, middleX, door.top() + height - 1, 0, 1)
                : hasFloor(pixels, door.left(), middleY, -1, 0) && hasFloor(pixels, door.left() + width - 1, middleY, 1, 0);
    }

    private static boolean hasFloor(int[] pixels, int x, int y, int stepX, int stepY) {
        for (int step = 1; step <= DOOR_REACH; step++) {
            if (isInside(x + stepX * step, y + stepY * step) && isFloor(pixels[(y + stepY * step) * SIZE + x + stepX * step])) {
                return true;
            }
        }
        return false;
    }

    /** Draws a door like the others in the picture. */
    private static void add(MissingDoor door, int[] pixels) {
        for (int along = 0; along < 4; along++) {
            for (int across = 0; across < 3; across++) {
                int x = door.left() + (door.wide() ? along : across);
                int y = door.top() + (door.wide() ? across : along);
                pixels[y * SIZE + x] = across == 1 ? DOOR_MIDDLE : DOOR_EDGE;
            }
        }
    }

    static MapPicture read(int[] pixels, int shiftX, int shiftZ) {
        int[] rooms = new int[SIZE * SIZE];
        int roomCount = 0;
        boolean[] doorSeen = new boolean[SIZE * SIZE];
        List<int[]> doorAreas = new ArrayList<>();
        for (int start = 0; start < pixels.length; start++) {
            if (isFloor(pixels[start]) && rooms[start] == 0) {
                roomCount++;
                fillRoom(pixels, rooms, start, roomCount);
            } else if (isDoor(pixels[start]) && !doorSeen[start]) {
                doorAreas.add(doorArea(pixels, doorSeen, start));
            }
        }
        joinSplitRooms(pixels, rooms, findDoors(rooms, doorAreas, shiftX, shiftZ), roomCount);
        return new MapPicture(pixels, rooms, roomCount, findDoors(rooms, doorAreas, shiftX, shiftZ), shiftX, shiftZ);
    }

    private static List<Door> findDoors(int[] rooms, List<int[]> areas, int shiftX, int shiftZ) {
        List<Door> doors = new ArrayList<>();
        for (int[] area : areas) {
            doors.add(door(rooms, area, doors, shiftX, shiftZ));
        }
        return doors;
    }

    /**
     * A thin line of wall can go through the middle of a room, such as a ledge on ruins, so its floor looks like two rooms.
     * Nearly every room has at least 2 doors. So two areas with only 1 door each and a line of 1 block between them are
     * one room, and an area without doors belongs to what is next to it. In the recorded games nobody walked between any
     * other areas without using a door.
     */
    private static void joinSplitRooms(int[] pixels, int[] rooms, List<Door> doors, int roomCount) {
        int[] doorCount = new int[roomCount + 1];
        for (Door door : doors) {
            doorCount[door.firstRoom()]++;
            doorCount[door.secondRoom()]++;
        }
        int[] before = rooms.clone();
        for (int block = 0; block < rooms.length; block++) {
            if (before[block] != 0 || isDoor(pixels[block])) {
                continue;
            }
            for (int step : new int[]{1, SIZE}) {
                if (block < step || block + step >= rooms.length) {
                    continue;
                }
                int first = before[block - step];
                int second = before[block + step];
                if (first == 0 || second == 0 || first == second) {
                    continue;
                }
                int from = rooms[block - step];
                int to = rooms[block + step];
                if (from != to && isSplit(doorCount[first], doorCount[second])) {
                    for (int other = 0; other < rooms.length; other++) {
                        if (rooms[other] == from) {
                            rooms[other] = to;
                        }
                    }
                    // Each area only joins one other, or a speck between two rooms would connect them
                    doorCount[first] = Integer.MAX_VALUE;
                    doorCount[second] = Integer.MAX_VALUE;
                    from = to;
                }
                if (from == to) {
                    // The line becomes floor, so that paths can cross it
                    rooms[block] = to;
                }
            }
        }
    }

    private static boolean isSplit(int firstDoors, int secondDoors) {
        return firstDoors == 1 && secondDoors == 1 || Math.min(firstDoors, secondDoors) == 0 && Math.max(firstDoors, secondDoors) > 0;
    }

    private static boolean isDoor(int color) {
        return color >>> 24 != 0 && DOORS.contains(color & 0xFFFFFF);
    }

    private static boolean isFloor(int color) {
        return color >>> 24 != 0 && !WALLS.contains(color & 0xFFFFFF) && !isDoor(color);
    }

    private static boolean isInside(int x, int y) {
        return x >= 0 && y >= 0 && x < SIZE && y < SIZE;
    }

    /** Spreads from one block to all floor connected to it. */
    private static void fillRoom(int[] pixels, int[] rooms, int start, int room) {
        ArrayDeque<Integer> open = new ArrayDeque<>();
        open.add(start);
        rooms[start] = room;
        while (!open.isEmpty()) {
            int block = open.remove();
            for (int[] side : SIDES) {
                int x = block % SIZE + side[0];
                int y = block / SIZE + side[1];
                if (isInside(x, y) && rooms[y * SIZE + x] == 0 && isFloor(pixels[y * SIZE + x])) {
                    rooms[y * SIZE + x] = room;
                    open.add(y * SIZE + x);
                }
            }
        }
    }

    /** The left, top, right and bottom of a door's pixels. */
    private static int[] doorArea(int[] pixels, boolean[] seen, int start) {
        int[] area = {SIZE, SIZE, 0, 0};
        ArrayDeque<Integer> open = new ArrayDeque<>();
        open.add(start);
        seen[start] = true;
        while (!open.isEmpty()) {
            int block = open.remove();
            area[0] = Math.min(area[0], block % SIZE);
            area[1] = Math.min(area[1], block / SIZE);
            area[2] = Math.max(area[2], block % SIZE);
            area[3] = Math.max(area[3], block / SIZE);
            for (int[] side : SIDES) {
                int x = block % SIZE + side[0];
                int y = block / SIZE + side[1];
                if (isInside(x, y) && !seen[y * SIZE + x] && isDoor(pixels[y * SIZE + x])) {
                    seen[y * SIZE + x] = true;
                    open.add(y * SIZE + x);
                }
            }
        }
        return area;
    }

    private static Door door(int[] rooms, int[] area, List<Door> others, int shiftX, int shiftZ) {
        // A door is 4 blocks wide and 3 deep, so its short side is the way through
        boolean eastWest = area[2] - area[0] < area[3] - area[1];
        int middleX = (area[0] + area[2]) / 2;
        int middleY = (area[1] + area[3]) / 2;
        int first = eastWest ? roomBeside(rooms, area[0], middleY, -1, 0) : roomBeside(rooms, middleX, area[1], 0, -1);
        int second = eastWest ? roomBeside(rooms, area[2], middleY, 1, 0) : roomBeside(rooms, middleX, area[3], 0, 1);
        int width = area[2] - area[0] + 1;
        int height = area[3] - area[1] + 1;
        double x = area[0] + width / 2.0 - HALF + shiftX;
        double z = area[1] + height / 2.0 - HALF + shiftZ;
        return new Door(x, z, area[0], area[1], width, height, first, second, color(x, z, others));
    }

    private static int roomBeside(int[] rooms, int x, int y, int stepX, int stepY) {
        for (int step = 1; step <= DOOR_REACH; step++) {
            if (isInside(x + stepX * step, y + stepY * step) && rooms[(y + stepY * step) * SIZE + x + stepX * step] != 0) {
                return rooms[(y + stepY * step) * SIZE + x + stepX * step];
            }
        }
        return 0;
    }

    /** The color whose closest other door is the furthest away, so doors next to each other never look the same. */
    private static int color(double x, double z, List<Door> others) {
        double[] closest = new double[COLORS.length];
        Arrays.fill(closest, Double.MAX_VALUE);
        for (Door other : others) {
            for (int index = 0; index < COLORS.length; index++) {
                if (COLORS[index] == other.color()) {
                    closest[index] = Math.min(closest[index], Math.hypot(other.x() - x, other.z() - z));
                }
            }
        }
        int best = 0;
        for (int index = 1; index < COLORS.length; index++) {
            if (closest[index] > closest[best]) {
                best = index;
            }
        }
        return COLORS[best];
    }

    /** The middle of a pixel of the picture, in the world. */
    public double worldX(int x) {
        return x + 0.5 - HALF + shiftX;
    }

    public double worldZ(int y) {
        return y + 0.5 - HALF + shiftZ;
    }

    public int roomOf(int x, int y) {
        return isInside(x, y) ? rooms[y * SIZE + x] : 0;
    }

    /** The room at a place in the world, or the closest one within a few blocks. 0 if there is none. */
    public int roomAt(double worldX, double worldZ) {
        int x = (int) Math.floor(worldX) + HALF - shiftX;
        int y = (int) Math.floor(worldZ) + HALF - shiftZ;
        int found = roomOf(x, y);
        for (int distance = 1; found == 0 && distance <= ROOM_REACH; distance++) {
            for (int[] side : SIDES) {
                if (found == 0) {
                    found = roomOf(x + side[0] * distance, y + side[1] * distance);
                }
            }
        }
        return found;
    }

    /** Whether this is the large round room in the middle. On ruins, the stronghold inside it is a room of its own. */
    public boolean isMiddle(int room) {
        return room != 0 && (room == roomAt(0, 0) || room == roomAt(0, -IN_ROUND_ROOM));
    }

    /** The round room in the middle and the stronghold inside it count as one. All other rooms stay the same. */
    public int wholeRoom(int room) {
        if (!isMiddle(room)) {
            return room;
        }
        return middleRoom();
    }

    /** The round room in the middle, or whichever room is there. */
    public int middleRoom() {
        int round = roomAt(0, -IN_ROUND_ROOM);
        return round != 0 ? round : roomAt(0, 0);
    }

    public boolean isInRoundRoom(double worldX, double worldZ) {
        return Math.hypot(worldX, worldZ) <= IN_ROUND_ROOM;
    }

    /** The whole room at a place in the world. The walls of the stronghold count as the round room around it. */
    public int wholeRoomAt(double worldX, double worldZ) {
        int room = roomAt(worldX, worldZ);
        return room == 0 && isInRoundRoom(worldX, worldZ) ? middleRoom() : wholeRoom(room);
    }

    /** Which pixels to color for a whole room: without the gaps and notches that pillars and furniture leave in it. */
    boolean[] shapeOf(int wholeRoom) {
        return shapes.computeIfAbsent(wholeRoom, this::findShape);
    }

    private boolean[] findShape(int wholeRoom) {
        boolean[] room = new boolean[SIZE * SIZE];
        boolean[] taken = new boolean[SIZE * SIZE];
        for (int block = 0; block < room.length; block++) {
            int number = wholeRoom(rooms[block]);
            room[block] = number == wholeRoom;
            taken[block] = number != 0 && number != wholeRoom;
        }
        for (Door door : doors) {
            for (int y = Math.max(door.top(), 0); y < Math.min(door.top() + door.height(), SIZE); y++) {
                for (int x = Math.max(door.left(), 0); x < Math.min(door.left() + door.width(), SIZE); x++) {
                    // The gates of the stronghold are inside of the room
                    taken[y * SIZE + x] |= !door.isStronghold();
                }
            }
        }
        // Growing and then shrinking by the same amount only fills small gaps
        boolean[] shape = spread(spread(room, true), false);
        boolean[] outside = outsideOf(shape);
        for (int block = 0; block < shape.length; block++) {
            shape[block] = room[block] || !outside[block] && !taken[block];
        }
        return shape;
    }

    /** Grows a shape by a few blocks in all directions, or grows everything around it, which makes it smaller. */
    private static boolean[] spread(boolean[] shape, boolean grow) {
        boolean[] result = shape.clone();
        for (int block = 0; block < shape.length; block++) {
            if (shape[block] != grow) {
                continue;
            }
            for (int y = Math.max(block / SIZE - GAP, 0); y <= Math.min(block / SIZE + GAP, SIZE - 1); y++) {
                for (int x = Math.max(block % SIZE - GAP, 0); x <= Math.min(block % SIZE + GAP, SIZE - 1); x++) {
                    result[y * SIZE + x] = grow;
                }
            }
        }
        return result;
    }

    /** Everything you can reach from the corner of the picture without crossing the shape. */
    private static boolean[] outsideOf(boolean[] shape) {
        boolean[] outside = new boolean[SIZE * SIZE];
        ArrayDeque<Integer> open = new ArrayDeque<>(List.of(0));
        outside[0] = true;
        while (!open.isEmpty()) {
            int block = open.remove();
            for (int[] step : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = block % SIZE + step[0];
                int y = block / SIZE + step[1];
                if (isInside(x, y) && !shape[y * SIZE + x] && !outside[y * SIZE + x]) {
                    outside[y * SIZE + x] = true;
                    open.add(y * SIZE + x);
                }
            }
        }
        return outside;
    }

    /** The number of the pixel at a place in the world, counted row by row, or -1 outside of the map. */
    public int blockAt(double worldX, double worldZ) {
        int x = (int) Math.floor(worldX) + HALF - shiftX;
        int y = (int) Math.floor(worldZ) + HALF - shiftZ;
        return isInside(x, y) ? y * SIZE + x : -1;
    }

    public List<Door> doorsOf(int room) {
        return room == 0 ? List.of() : doors.stream().filter(door -> door.firstRoom() == room || door.secondRoom() == room).toList();
    }
}
