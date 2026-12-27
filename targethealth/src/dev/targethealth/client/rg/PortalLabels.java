// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import dev.targethealth.client.rg.PortalMarkers.Marker;
import dev.targethealth.client.Extras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Writes how many portals are left next to the portal circles, on both full maps and the custom minimap: 1 for a single, 3 for a new
 * cluster.
 *
 * The circles look the same for both types, so the type comes from the chat message. A new circle appears
 * together with each message, and this pairs them up in order.
 *
 * The server doesn't send the number. Each portal works once, so this keeps count of the used ones:
 * - Seeing the portals themselves gives the exact number.
 * - A cluster's circle often moves when one of its portals is used.
 * - The chat says when someone escapes. If only one cluster has more than one portal left, and no circle moved or
 *   disappeared at that moment, it was one of its portals.
 * If none of these tell, the number stays too high until the circle disappears.
 */
public final class PortalLabels {
    /** A message and a circle further apart than this don't belong together. */
    private static final long PAIRING_MILLIS = 3000;
    /** When someone uses one portal of a cluster, its circle moves by about a block. */
    private static final double SAME_CIRCLE_BLOCKS = 2;

    // Sizes from Ravengard's resource pack, which draws the maps
    private static final float FULL_MAP_LETTER_SIZE = 1.5F;
    /** From the middle of a circle to its lower right edge, in both directions. */
    private static final float EDGE = 11;

    /** The mirror you escape through. A cluster has 3. */
    public static final String PORTAL_MODEL = "item/gameplay/portals/exit_portal";
    private static final int CLUSTER_SIZE = 3;
    /** The portals of a cluster are less than a block apart. */
    private static final double SAME_CLUSTER_BLOCKS = 2;
    private static final double MAX_CIRCLE_DISTANCE = 12;
    private static final double SIGHT_BLOCKS = 32;

    private static final Pattern ESCAPED = Pattern.compile("You have escaped!|\\w{1,16} has escaped with 👑[\\d,]+!");
    /** The map can change a bit before or after the message. */
    private static final long ESCAPE_MILLIS = 2000;

    private record NewMarker(Marker marker, long time) {
    }

    private record NewMessage(PortalTracker.Type type, long time) {
    }

    private static final Set<Marker> SEEN = new HashSet<>();
    private static final Map<Marker, PortalTracker.Type> TYPES = new HashMap<>();
    private static final Map<Marker, Integer> LEFT = new HashMap<>();
    private static final Deque<NewMarker> NEW_MARKERS = new ArrayDeque<>();
    private static final Deque<NewMessage> NEW_MESSAGES = new ArrayDeque<>();
    private static final Deque<Long> ESCAPES = new ArrayDeque<>();
    /** When a circle last moved or disappeared, or a number changed because the portals were in view. */
    private static long lastUse;
    private static boolean sawFirstMap;
    /** Circles aren't exactly on their portals, but they are all off by the same amount in a game. */
    private static double[] circleOffset;
    private static int ticks;
    private static List<Marker> fullMap = List.of();

    private static final int SINGLE_COLOR = 0xFFFFFFFF;
    private static final int CLUSTER_COLOR = 0xFFFF9F43;

    private PortalLabels() {
    }

    public static void clear() {
        SEEN.clear();
        TYPES.clear();
        LEFT.clear();
        circleOffset = null;
        ESCAPES.clear();
        lastUse = 0;
        NEW_MARKERS.clear();
        NEW_MESSAGES.clear();
        sawFirstMap = false;
        fullMap = List.of();
    }

    public static void onPortal(PortalTracker.Type type, long now) {
        NEW_MESSAGES.add(new NewMessage(type, now));
    }

    public static void onMessage(String text, long now) {
        if (ESCAPED.matcher(text.replaceAll("§.", "").strip()).matches()) {
            ESCAPES.add(now);
        }
    }

    private static void countEscapes(long now) {
        while (!ESCAPES.isEmpty() && now - ESCAPES.peek() > ESCAPE_MILLIS) {
            long escape = ESCAPES.remove();
            if (Math.abs(lastUse - escape) <= ESCAPE_MILLIS) {
                continue;
            }
            // With an unknown number on the map, it could have been that one
            List<Marker> possible = fullMap.stream().filter(marker -> LEFT.getOrDefault(marker, CLUSTER_SIZE) > 1).toList();
            if (possible.size() == 1 && LEFT.containsKey(possible.getFirst())) {
                LEFT.merge(possible.getFirst(), -1, Integer::sum);
            }
        }
    }

    public static void tick(Minecraft client, long now) {
        if (!PortalMarkers.isMap(TabScreen.header)) {
            // In a lobby, or the first map hasn't arrived yet
            fullMap = List.of();
            return;
        }
        List<Marker> gone = new ArrayList<>(fullMap);
        fullMap = PortalMarkers.onFullMap();
        gone.removeAll(fullMap);
        if (!gone.isEmpty()) {
            lastUse = now;
        }
        for (Marker marker : fullMap) {
            // Portals from before you joined had no message, so their type can't be known
            if (SEEN.add(marker) && sawFirstMap && !isMovedCircle(marker, gone)) {
                NEW_MARKERS.add(new NewMarker(marker, now));
            }
        }
        sawFirstMap = true;
        NEW_MARKERS.removeIf(marker -> now - marker.time() > PAIRING_MILLIS);
        NEW_MESSAGES.removeIf(message -> now - message.time() > PAIRING_MILLIS);
        while (!NEW_MARKERS.isEmpty() && !NEW_MESSAGES.isEmpty()) {
            Marker marker = NEW_MARKERS.remove().marker();
            PortalTracker.Type type = NEW_MESSAGES.remove().type();
            TYPES.put(marker, type);
            LEFT.put(marker, type == PortalTracker.Type.CLUSTER ? CLUSTER_SIZE : 1);
        }
        if (++ticks % 10 == 0 && client.level != null && client.player != null && !fullMap.isEmpty()) {
            countPortalsInView(client, now);
        }
        countEscapes(now);
    }

    private static void countPortalsInView(Minecraft client, long now) {
        List<Entity> portals = new ArrayList<>();
        for (Entity entity : client.level.entitiesForRendering()) {
            if (PORTAL_MODEL.equals(Models.of(entity))) {
                portals.add(entity);
            }
        }
        while (!portals.isEmpty()) {
            Entity first = portals.getFirst();
            List<Entity> cluster = portals.stream().filter(portal -> portal.distanceTo(first) < SAME_CLUSTER_BLOCKS).toList();
            portals.removeAll(cluster);
            if (cluster.stream().anyMatch(portal -> canSee(client, portal))) {
                Marker circle = circleOf(cluster);
                Integer before = circle == null ? null : LEFT.put(circle, cluster.size());
                if (before != null && before > cluster.size()) {
                    lastUse = now;
                }
            }
        }
    }

    /** Close enough that all portals of a cluster are loaded, and nothing solid in between. */
    private static boolean canSee(Minecraft client, Entity portal) {
        return client.player.distanceTo(portal) <= SIGHT_BLOCKS
                && client.player.hasLineOfSight(portal, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, portal.getY() + 1);
    }

    /** The circle that belongs to these portals, or null if that isn't certain. */
    private static Marker circleOf(List<Entity> cluster) {
        double x = cluster.stream().mapToDouble(Entity::getX).average().orElseThrow();
        double z = cluster.stream().mapToDouble(Entity::getZ).average().orElseThrow();
        if (circleOffset != null) {
            for (Marker marker : fullMap) {
                if (Math.hypot(marker.worldX() - x - circleOffset[0], marker.worldZ() - z - circleOffset[1]) <= SAME_CIRCLE_BLOCKS) {
                    return marker;
                }
            }
            return null;
        }
        List<Marker> close = fullMap.stream()
                .filter(marker -> Math.hypot(marker.worldX() - x, marker.worldZ() - z) <= MAX_CIRCLE_DISTANCE).toList();
        if (close.size() != 1) {
            return null;
        }
        circleOffset = new double[]{close.getFirst().worldX() - x, close.getFirst().worldZ() - z};
        return close.getFirst();
    }

    /** If the circle is one that just moved a little, it keeps its type and doesn't use up a message. */
    private static boolean isMovedCircle(Marker marker, List<Marker> gone) {
        for (Marker old : gone) {
            if (Math.hypot(marker.worldX() - old.worldX(), marker.worldZ() - old.worldZ()) <= SAME_CIRCLE_BLOCKS) {
                gone.remove(old);
                if (TYPES.containsKey(old)) {
                    TYPES.put(marker, TYPES.get(old));
                }
                if (LEFT.containsKey(old)) {
                    LEFT.put(marker, Math.max(1, LEFT.get(old) - 1));
                }
                return true;
            }
        }
        return false;
    }

    /** Null if it isn't known. */
    public static PortalTracker.Type typeOf(Marker marker) {
        return TYPES.get(marker);
    }

    /** On Ravengard's own full map, while the player list key is held. The custom map calls draw itself. */
    public static void drawFullMap(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!Extras.graphics || !Extras.portalLabels || fullMap.isEmpty() || !client.options.keyPlayerList.isDown() || client.gui.screen() instanceof MapScreen) {
            return;
        }
        graphics.nextStratum();
        draw(graphics, new CustomMap.View(graphics.guiWidth() / 2.0, graphics.guiHeight() / 2.0, 0, 0, MapView.scale(), 0), true);
    }

    /** Small and at the lower right of the circle, so the number isn't in the way. */
    public static void draw(GuiGraphicsExtractor graphics, CustomMap.View view, boolean full) {
        if (!Extras.graphics || !Extras.portalLabels) {
            return;
        }
        for (Marker marker : fullMap) {
            label(graphics, Minecraft.getInstance().font, LEFT.get(marker), view.screenX(marker.worldX(), marker.worldZ()) + EDGE * view.scale(),
                    view.screenY(marker.worldX(), marker.worldZ()) + EDGE * view.scale(), view.scale() * (full ? FULL_MAP_LETTER_SIZE : 1));
        }
    }

    private static void label(GuiGraphicsExtractor graphics, Font font, Integer portals, float x, float y, float scale) {
        if (portals == null) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        // Digits are 5 pixels wide and 7 tall, so this centers them
        graphics.pose().translate(-2.5F, -3.5F);
        HudStyle.outlined(graphics, font, Component.literal(String.valueOf(portals)), 0, 0,
                portals > 1 ? CLUSTER_COLOR : SINGLE_COLOR);
        graphics.pose().popMatrix();
    }
}
