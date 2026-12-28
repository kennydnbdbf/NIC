// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import dev.targethealth.client.rg.PortalMarkers.Marker;
import dev.targethealth.client.rg.RoutePlanner.Spot;
import dev.targethealth.client.rg.ZoneRecorder.Zone;
import dev.targethealth.client.Extras;
import dev.targethealth.client.boss.BossMarkers;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The mod's own copy of Ravengard's two maps. It shows the same things, but follows your own position every frame
 * instead of waiting for the server, so it moves smoothly. The minimap can also turn with you.
 *
 * Everything on it comes from what Ravengard sends for its own maps. Only you, and teammates your game knows the place
 * of, are drawn from the world. Ravengard's own full map stays on Minecraft's player list key.
 */
public final class CustomMap {
    /** All pictures of Ravengard's minimap. Each has its own line in the sidebar. */
    private static final String MINIMAP_ICONS = "\uE100\uE101\uE102\uE103\uE104\uE105\uE106\uE10D\uE10E\uE10F\uF255\uF25B"
            + "\uE110\uE111\uE112\uE113\uE114\uE115\uF25D\uF25E\uF25F\uF260\uF261\uF262";
    private static final String DEATH = "\uF25B";
    private static final String BLUE_PORTAL = "\uE104";
    private static final String RED_PORTAL = "\uE105";
    private static final String[] TEAMMATES = {"\uE103", "\uE106"};
    /** A dashed line that Ravengard shows on the minimap while you have to reach the zone. */
    private static final String GUIDE = "\uE10D";

    // From Ravengard's shader
    private static final double MINIMAP_CENTER = 84.5;
    private static final float CANVAS_RADIUS = 67.5F;
    private static final int RED_ZONE = 0x40FF0000;
    private static final int ZONE_BORDER = 0xFF891A1D;
    private static final int WHITE = 0xFFFFFFFF;
    private static final long PULSE_MILLIS = 1250;
    private static final float PULSE_RADIUS = 21.5F;

    private static final int MAP_PIXELS = MapPicture.SIZE;
    /** In GUI pixels. */
    private static final float YOUR_ARROW = 13;
    private static final float TEAMMATE_ARROW = 11.5F;
    private static final int OUTSIDE = 0xFF14141C;
    /** In blocks on the full map. */
    private static final double DEATH_CLICK = 6;
    private static final double JUMP = 40;

    /** X's you clicked away. They stay hidden until Ravengard removes them. */
    private static final Set<Marker> HIDDEN = new HashSet<>();
    private static final Glide[] GLIDES = {new Glide(), new Glide()};

    // Read again whenever Ravengard sends a new map
    private static Component read;
    private static List<Marker> deaths = List.of();
    private static List<Marker> bluePortals = List.of();
    private static List<Marker> redPortals = List.of();
    private static Zone wall;
    private static Zone next;
    /** The end of the guide line in the world, or null. */
    private static Spot guide;

    private CustomMap() {
    }

    /** Moves to each new place over a moment, for teammates too far away for your game to know where they are. */
    private static final class Glide {
        private double x;
        private double z;
        private float yaw;
        private long time;

        private void to(double newX, double newZ, float newYaw) {
            long now = System.currentTimeMillis();
            // The part of the way still left goes down the same at any frame rate
            double part = time == 0 || Math.hypot(newX - x, newZ - z) > JUMP ? 1 : 1 - Math.exp((time - now) / 150.0);
            x += (newX - x) * part;
            z += (newZ - z) * part;
            yaw += (float) (Mth.wrapDegrees(newYaw - yaw) * part);
            time = now;
        }
    }

    /** Where a map is on the screen, which place is in its middle, its size, and how far it is turned, in radians. */
    public record View(double left, double top, double x, double z, float scale, float turn) {
        public float screenX(double worldX, double worldZ) {
            return (float) (left + ((worldX - x) * Math.cos(turn) - (worldZ - z) * Math.sin(turn)) * scale);
        }

        public float screenY(double worldX, double worldZ) {
            return (float) (top + ((worldX - x) * Math.sin(turn) + (worldZ - z) * Math.cos(turn)) * scale);
        }
    }

    public static void onJoin() {
        HIDDEN.clear();
        read = null;
        // Without a header they aren't read again, and the old ones would stay
        deaths = bluePortals = redPortals = List.of();
        wall = next = null;
        guide = null;
        for (Glide glide : GLIDES) {
            glide.time = 0;
        }
    }

    /** Whether there is a map to draw. That is all MapScreen needs, the setting is only for the minimap. */
    static boolean isLoaded() {
        return MapPicture.current() != null && MapView.isAvailable();
    }

    /** Whether to use this instead of Ravengard's minimap. */
    public static boolean isOn() {
        return Extras.graphics && Extras.customMap && isLoaded();
    }

    /** While the player list key is held: your route and doors on top of Ravengard's own map. */
    public static void drawTab(GuiGraphicsExtractor graphics, float partialTick) {
        Minecraft client = Minecraft.getInstance();
        if (client.options.keyPlayerList.isDown() && !(client.gui.screen() instanceof MapScreen) && isLoaded() && Extras.graphics) {
            drawRouteOnRavengardsMap(graphics);
        }
    }

    /** Whether to leave out a line of the sidebar, because it is a part of Ravengard's minimap. */
    public static boolean replaces(Component line) {
        return isOn() && line.getString().chars().anyMatch(letter -> MINIMAP_ICONS.indexOf(letter) >= 0);
    }

    public static void tick(Minecraft client) {
        if (!isOn()) {
            return;
        }
        guide = null;
        for (Component line : PortalMarkers.sidebarLines(client)) {
            for (Marker marker : PortalMarkers.find(line, GUIDE)) {
                double[] middle = MapView.minimapMiddle(client);
                guide = new Spot(middle[0] + (marker.color() >> 12) / 2.0 - 1024, middle[1] + (marker.color() & 0xFFF) / 2.0 - 1024);
            }
        }
    }

    private static void readHeader() {
        Component header = TabScreen.header;
        if (header == read) {
            return;
        }
        read = header;
        if (header == null) {
            header = Component.empty();
        }
        deaths = PortalMarkers.find(header, DEATH);
        // If someone dies at the same place later, that is a new X
        HIDDEN.retainAll(deaths);
        bluePortals = PortalMarkers.find(header, BLUE_PORTAL);
        redPortals = PortalMarkers.find(header, RED_PORTAL);
        wall = ZoneRecorder.find(header, ZoneRecorder.WALL, Minecraft.getInstance().font);
        next = ZoneRecorder.find(header, ZoneRecorder.NEXT, Minecraft.getInstance().font);
    }

    /** All X's on the map, also those you clicked away and while the custom minimap is off. */
    public static List<Marker> deaths() {
        readHeader();
        return deaths;
    }

    /** The X's you haven't clicked away. */
    static List<Marker> shownDeaths() {
        readHeader();
        return deaths.stream().filter(death -> !HIDDEN.contains(death)).toList();
    }

    /** Hides the X at a place on the map. False if there is none. */
    static boolean hideDeath(double x, double z) {
        for (Marker death : shownDeaths()) {
            if (Math.hypot(death.worldX() - x, death.worldZ() - z) <= DEATH_CLICK) {
                HIDDEN.add(death);
                return true;
            }
        }
        return false;
    }

    static View minimapView(double guiWidth, double x, double z, float yaw) {
        // Looking south is 0, and the map has north at the top
        float turn = Extras.rotateMinimap ? (float) Math.toRadians(-yaw - 180) : 0;
        return new View(guiWidth - MINIMAP_CENTER, MINIMAP_CENTER, x, z, 1, turn);
    }

    public static void drawMinimap(GuiGraphicsExtractor graphics, float partialTick) {
        Minecraft client = Minecraft.getInstance();
        Entity you = client.getCameraEntity() == null ? client.player : client.getCameraEntity();
        if (!isOn() || you == null) {
            return;
        }
        Vec3 place = you.getPosition(partialTick);
        float yaw = you.getViewYRot(partialTick);
        View view = minimapView(graphics.guiWidth(), place.x, place.z, yaw);
        int size = MapTextures.FRAME_SIZE;
        int left = graphics.guiWidth() - size - 7;
        snowrain.ui.RavenWidget.MAP.begin(graphics,left,7,size,size);
        try {
            graphics.nextStratum();
            picture(graphics, MapTextures.BACKGROUND, left, 7, size, size, WHITE);
            graphics.enableScissor(left + 10, 17, left + size - 10, size - 3);
            draw(graphics, view, you, partialTick, false, MapTextures.MINIMAP_OVERLAY);
            graphics.disableScissor();
            graphics.nextStratum();
            picture(graphics, MapTextures.FRAME, left, 7, size, size, WHITE);
            drawNorth(graphics, view);
        } finally { graphics.pose().popMatrix(); }
    }

    /** Moves along the frame to where north is. */
    private static void drawNorth(GuiGraphicsExtractor graphics, View view) {
        double x = Math.sin(view.turn());
        double y = -Math.cos(view.turn());
        double toFrame = (CANVAS_RADIUS + 2) / Math.max(Math.abs(x), Math.abs(y));
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) (view.left() + x * toFrame - MapTextures.NORTH_WIDTH / 2.0),
                (float) (view.top() + y * toFrame - MapTextures.NORTH_HEIGHT / 2.0));
        picture(graphics, MapTextures.NORTH, 0, 0, MapTextures.NORTH_WIDTH, MapTextures.NORTH_HEIGHT, WHITE);
        graphics.pose().popMatrix();
    }

    /** At the same place and size as Ravengard's. North is always at the top. */
    static void drawFull(GuiGraphicsExtractor graphics, float partialTick, boolean withRoute) {
        Minecraft client = Minecraft.getInstance();
        Entity you = client.getCameraEntity() == null ? client.player : client.getCameraEntity();
        View view = startFull(graphics);
        draw(graphics, view, you, partialTick, true, withRoute ? MapTextures.OVERLAY : null);
        graphics.disableScissor();
    }

    /** Draws the frame of the full map. Until disableScissor, nothing is drawn outside of it. */
    private static View startFull(GuiGraphicsExtractor graphics) {
        float scale = MapView.scale();
        int middleX = graphics.guiWidth() / 2;
        int middleY = graphics.guiHeight() / 2;
        int radius = Math.round(MapView.WORLD_RADIUS * scale);
        graphics.nextStratum();
        HudStyle.frame(graphics, middleX - radius, middleY - radius, radius * 2, radius * 2);
        graphics.nextStratum();
        HudStyle.rectangle(graphics, middleX - radius, middleY - radius, radius * 2, radius * 2, OUTSIDE);
        graphics.enableScissor(middleX - radius, middleY - radius, middleX + radius, middleY + radius);
        return new View(middleX, middleY, 0, 0, scale, 0);
    }

    /** Your route and the doors on top of Ravengard's own full map, which stays on the player list key. */
    static void drawRouteOnRavengardsMap(GuiGraphicsExtractor graphics) {
        MapPicture map = MapPicture.current();
        if (map == null) {
            return;
        }
        graphics.nextStratum();
        graphics.pose().pushMatrix();
        graphics.pose().translate(graphics.guiWidth() / 2F, graphics.guiHeight() / 2F);
        graphics.pose().scale(MapView.scale(), MapView.scale());
        picture(graphics, MapTextures.OVERLAY, map.shiftX - MAP_PIXELS / 2, map.shiftZ - MAP_PIXELS / 2, MAP_PIXELS, MAP_PIXELS, WHITE);
        graphics.pose().popMatrix();
    }

    /** From the bottom to the top: the map, the zone, your route, portals, X's, teammates, and you. */
    private static void draw(GuiGraphicsExtractor graphics, View view, Entity you, float partialTick, boolean full,
            Identifier overlay) {
        readHeader();
        MapPicture map = MapPicture.current();
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) view.left(), (float) view.top());
        graphics.pose().rotate(view.turn());
        graphics.pose().scale(view.scale(), view.scale());
        // From here on, one step is one block
        graphics.pose().translate((float) -view.x(), (float) -view.z());
        picture(graphics, MapTextures.PICTURE, map.shiftX - MAP_PIXELS / 2, map.shiftZ - MAP_PIXELS / 2, MAP_PIXELS, MAP_PIXELS, WHITE);
        graphics.nextStratum();
        if (Extras.mapZone) drawZone(graphics, 1 / Math.max(view.scale(), 1));
        graphics.nextStratum();
        // After the zone, so that its red isn't on top
        if (overlay != null) {
            picture(graphics, overlay, map.shiftX - MAP_PIXELS / 2, map.shiftZ - MAP_PIXELS / 2, MAP_PIXELS, MAP_PIXELS, WHITE);
        }
        graphics.nextStratum();
        if (Extras.mapZone && guide != null && !full) {
            dashes(graphics, view.x(), view.z(), guide);
        }
        graphics.pose().popMatrix();
        graphics.nextStratum();

        if (Extras.mapPortals) for (Marker portal : bluePortals) {
            icon(graphics, view, MapTextures.BLUE_PORTAL, portal.worldX(), portal.worldZ(), MapTextures.PORTAL_SIZE);
        }
        if (Extras.mapPortals) for (Marker portal : redPortals) {
            icon(graphics, view, MapTextures.RED_PORTAL, portal.worldX(), portal.worldZ(), MapTextures.PORTAL_SIZE);
        }
        graphics.nextStratum();
        PortalLabels.draw(graphics, view, full);
        List<Marker> shown = shownDeaths();
        boolean circles = full && Extras.deathPings && !shown.isEmpty();
        if (Extras.mapDeaths) for (Marker death : shown) {
            icon(graphics, view, MapTextures.DEATH, death.worldX(), death.worldZ(), MapTextures.DEATH_SIZE);
            if (circles) {
                circle(graphics, view, death.worldX(), death.worldZ());
            }
        }
        graphics.nextStratum();
        BossMarkers.drawOn(graphics, view, full);
        if (Extras.mapTeammates) drawTeammates(graphics, view, you, partialTick);
        if (you != null) {
            Vec3 place = you.getPosition(partialTick);
            if (circles) {
                circle(graphics, view, place.x, place.z);
            }
            graphics.nextStratum();
            arrow(graphics, view, MapTextures.YOU, place.x, place.z, YOUR_ARROW, you.getViewYRot(partialTick));
        }
    }

    /** Red outside of the wall, and a white line where it will stop next. */
    private static void drawZone(GuiGraphicsExtractor graphics, float pixel) {
        if (next != null) {
            border(graphics, next, 2 * pixel, WHITE);
        }
        if (wall == null) {
            return;
        }
        float half = wall.size() / 2F;
        float left = (float) wall.centerX() - half;
        float top = (float) wall.centerZ() - half;
        float right = left + wall.size();
        float bottom = top + wall.size();
        float far = MAP_PIXELS * 2;
        area(graphics, -far, -far, far, top, RED_ZONE);
        area(graphics, -far, bottom, far, far, RED_ZONE);
        area(graphics, -far, top, left, bottom, RED_ZONE);
        area(graphics, right, top, far, bottom, RED_ZONE);
        if (wall.size() > 0) {
            border(graphics, wall, 2 * pixel, ZONE_BORDER);
        }
    }

    /** A line around the outside of a square. */
    private static void border(GuiGraphicsExtractor graphics, Zone zone, float width, int color) {
        float left = (float) zone.centerX() - zone.size() / 2F;
        float top = (float) zone.centerZ() - zone.size() / 2F;
        float right = left + zone.size();
        float bottom = top + zone.size();
        area(graphics, left - width, top - width, right + width, top, color);
        area(graphics, left - width, bottom, right + width, bottom + width, color);
        area(graphics, left - width, top, left, bottom, color);
        area(graphics, right, top, right + width, bottom, color);
    }

    private static void area(GuiGraphicsExtractor graphics, float left, float top, float right, float bottom, int color) {
        if (right <= left || bottom <= top) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(left, top);
        graphics.pose().scale(right - left, bottom - top);
        HudStyle.rectangle(graphics, 0, 0, 1, 1, color);
        graphics.pose().popMatrix();
    }

    private static void line(GuiGraphicsExtractor graphics, double fromX, double fromZ, double toX, double toZ, float width, int color) {
        float length = (float) Math.hypot(toX - fromX, toZ - fromZ);
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) fromX, (float) fromZ);
        graphics.pose().rotate((float) Math.atan2(toZ - fromZ, toX - fromX));
        // A bit longer at both ends, so there is no gap at the corners
        area(graphics, -width / 2, -width / 2, length + width / 2, width / 2, color);
        graphics.pose().popMatrix();
    }

    private static void dashes(GuiGraphicsExtractor graphics, double x, double z, Spot to) {
        double length = Math.hypot(to.x() - x, to.z() - z);
        // Further is outside of the minimap
        for (double start = System.currentTimeMillis() / 80 % 8; start < Math.min(length, 100); start += 8) {
            double end = Math.min(start + 4, length);
            line(graphics, x + (to.x() - x) * start / length, z + (to.z() - z) * start / length,
                    x + (to.x() - x) * end / length, z + (to.z() - z) * end / length, 1, WHITE);
        }
    }

    private static void drawTeammates(GuiGraphicsExtractor graphics, View view, Entity you, float partialTick) {
        for (int index = 0; index < TEAMMATES.length; index++) {
            Player player = teammate(index);
            // If you are watching them, your own arrow is already there
            if (findTeammate(index, player, partialTick) && (player == null || player != you)) {
                Glide glide = GLIDES[index];
                arrow(graphics, view, MapTextures.TEAMMATES[index], glide.x, glide.z, TEAMMATE_ARROW, glide.yaw);
            }
        }
    }

    /**
     * Updates where a teammate is. False if nobody knows. Ravengard's map only has them once the round starts, and is always
     * a bit behind. So it is only used for teammates too far away for your game to know where they are.
     */
    static boolean findTeammate(int index, Player player, float partialTick) {
        Glide glide = GLIDES[index];
        if (player != null) {
            Vec3 place = player.getPosition(partialTick);
            glide.x = place.x;
            glide.z = place.z;
            glide.yaw = player.getViewYRot(partialTick);
            glide.time = System.currentTimeMillis();
            return true;
        }
        List<Marker> found = PortalMarkers.find(TabScreen.header, TEAMMATES[index]);
        if (found.isEmpty()) {
            glide.time = 0;
            return false;
        }
        Marker marker = found.getFirst();
        // The last 6 bits are the direction
        glide.to(marker.worldX(), marker.worldZ(), (marker.color() & 0x3F) * 360 / 64F);
        return true;
    }

    /** Null if your game doesn't know where they are, or it isn't certain who the marker stands for. */
    static Player teammate(int index) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return null;
        }
        return client.level.players().stream().filter(player -> !player.isSpectator() && TeammatePanel.isCertain(player)
                && TeammatePanel.nameOf(index).equals(player.getGameProfile().name())).findFirst().orElse(null);
    }

    /** Grows and fades, like on Ravengard's map. */
    private static void circle(GuiGraphicsExtractor graphics, View view, double x, double z) {
        float progress = (float) (System.currentTimeMillis() % PULSE_MILLIS) / PULSE_MILLIS;
        progress = 1 - (float) Math.pow(1 - progress, 3);
        int alpha = Math.round(255 * Math.clamp((1 - progress) * 4, 0, 1));
        float size = PULSE_RADIUS * 2 * progress * view.scale() / MapTextures.RING_SIZE;
        if (alpha < 8 || size <= 0) {
            return;
        }
        int half = MapTextures.RING_SIZE / 2;
        graphics.pose().pushMatrix();
        graphics.pose().translate(view.screenX(x, z), view.screenY(x, z));
        graphics.pose().scale(size, size);
        picture(graphics, MapTextures.RING, -half, -half, half * 2, half * 2, alpha << 24 | 0xFFFFFF);
        graphics.pose().popMatrix();
    }

    /** The same size on both maps. The picture points north, which is a yaw of 180. */
    private static void arrow(GuiGraphicsExtractor graphics, View view, Identifier picture, double x, double z, float size, float yaw) {
        int pixels = MapTextures.ARROW_SIZE;
        graphics.pose().pushMatrix();
        graphics.pose().translate(view.screenX(x, z), view.screenY(x, z));
        graphics.pose().rotate(view.turn() + (float) Math.toRadians(yaw + 180));
        graphics.pose().scale(size / pixels, size / pixels);
        picture(graphics, picture, -pixels / 2, -pixels / 2, pixels, pixels, WHITE);
        graphics.pose().popMatrix();
    }

    private static void icon(GuiGraphicsExtractor graphics, View view, Identifier picture, double x, double z, int size) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(view.screenX(x, z), view.screenY(x, z));
        graphics.pose().scale(view.scale(), view.scale());
        graphics.pose().translate(-size / 2F, -size / 2F);
        picture(graphics, picture, 0, 0, size, size, WHITE);
        graphics.pose().popMatrix();
    }

    private static void picture(GuiGraphicsExtractor graphics, Identifier picture, int x, int y, int width, int height, int color) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, picture, x, y, 0, 0, width, height, width, height, width, height, color);
    }
}
