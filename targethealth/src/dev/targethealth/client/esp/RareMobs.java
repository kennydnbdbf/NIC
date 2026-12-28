package dev.targethealth.client.esp;

import dev.targethealth.client.Extras;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/**
 * Alerts and marks rare creatures. Only entities the server sends to this client can be seen,
 * so this is not map-wide detection.
 */
public final class RareMobs implements ClientModInitializer, HudElement {
    private static final int GOLD = 0xFFFFD24A;
    private static final Map<String, String> NAMES = Map.of("mini_mimic", "Mini Mimic", "silver_mimic", "Silver Mimic");
    private static final int SCAN = 5, MEMORY = 60 * 20;
    private static final String[] COMPASS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private static final class Track {
        String id;
        int root, seen;
        Vec3 pos;
    }

    private final List<Track> tracks = new ArrayList<>();
    private Object level;
    private int ticks;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR,
                Identifier.fromNamespaceAndPath("targethealth", "rare_mobs"), this);
    }

    static boolean rare(String mobId) {
        return mobId != null && NAMES.containsKey(base(mobId));
    }

    private static String base(String mobId) {
        return mobId.endsWith("_elite") ? mobId.substring(0, mobId.length() - 6) : mobId;
    }

    public static void toggle() {
        Extras.rareTracker = !Extras.rareTracker;
        Extras.save();
    }

    public static void test() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) alert(mc, "Mini Mimic", mc.player.position().add(12, 0, -12));
    }

    private static boolean active() {
        return Extras.rareTracker && !Extras.off(Extras.killRare) && snowrain.ui.NicExtras.inRavengard();
    }

    private void tick(Minecraft mc) {
        if (mc.level != level) {
            level = mc.level;
            tracks.clear();
        }
        if (++ticks % SCAN != 0 || mc.level == null || mc.player == null) return;
        tracks.removeIf(t -> ticks - t.seen > MEMORY);
        if (!active()) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            String mob = MobEsp.mobOf(e);
            if (!rare(mob)) continue;
            String id = base(mob);
            Entity root = e.getRootVehicle(); // one mob is many display parts
            Vec3 pos = root.position();
            Track track = find(id, root.getId(), pos);
            boolean first = track == null;
            if (first) {
                track = new Track();
                track.id = id;
                tracks.add(track);
            }
            track.root = root.getId();
            track.pos = pos;
            track.seen = ticks;
            if (first) alert(mc, NAMES.get(id), pos);
        }
    }

    private Track find(String id, int root, Vec3 pos) {
        for (Track t : tracks) if (t.id.equals(id) && t.root == root) return t;
        for (Track t : tracks) if (t.id.equals(id) && t.pos.distanceToSqr(pos) <= 9) return t;
        return null;
    }

    private static void alert(Minecraft mc, String name, Vec3 at) {
        Vec3 me = mc.player.position();
        int sector = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(at.x - me.x, me.z - at.z)) / 45), 8);
        String detail = Math.round(me.distanceTo(at)) + "m " + COMPASS[sector];
        String where = Math.round(Math.floor(at.x)) + ", " + Math.round(Math.floor(at.y)) + ", " + Math.round(Math.floor(at.z));
        LoggerFactory.getLogger("targethealth").info("Rare creature: {} {} at {}", name, detail, where);
        if (Extras.graphics && Extras.rareTitle) {
            mc.gui.hud.setTimes(3, 50, 10);
            mc.gui.hud.setSubtitle(Component.literal(detail));
            mc.gui.hud.setTitle(snowrain.ui.RavenWidget.RARE.mark(Component.literal(name + "!").withColor(GOLD & 0xFFFFFF)));
        }
        mc.player.sendSystemMessage(Component.literal("[Rare] " + name + ": " + detail + " at " + where).withColor(GOLD & 0xFFFFFF));
        if (Extras.rareSound) mc.player.playSound(SoundEvents.BELL_BLOCK, 1, 1);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer self = mc.player;
        if (!Extras.graphics || self == null || mc.level == null || mc.level != level || mc.gui.hud.isHidden() || !active()) return;
        Vec3 me = self.getPosition(delta.getGameTimeDeltaPartialTick(true));
        for (Track t : tracks) {
            if (Extras.tracerRare && !Extras.off(Extras.killTracers)) Tracers.line(g, mc, t.pos.add(0, 0.5, 0), GOLD);
            String label = NAMES.get(t.id) + " " + Math.round(me.distanceTo(t.pos)) + "m"
                    + (ticks - t.seen > SCAN ? " (last seen)" : "");
            if (Extras.rareMarker) marker(g, mc, t.pos.add(0, 1.5, 0), label);
        }
    }

    /** A diamond and label at the world position, held at the screen edge when it is out of view. */
    private static void marker(GuiGraphicsExtractor g, Minecraft mc, Vec3 at, String label) {
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 to = at.subtract(camera.position());
        var f = camera.forwardVector();
        double halfW = g.guiWidth() / 2.0, halfH = g.guiHeight() / 2.0, maxX = halfW - 10, maxY = halfH - 20;
        double x = 0, y = 0;
        boolean onScreen = to.x * f.x() + to.y * f.y() + to.z * f.z() > 0.05;
        if (onScreen) {
            Vec3 ndc = mc.gameRenderer.projectPointToScreen(at);
            x = ndc.x * halfW;
            y = -ndc.y * halfH;
            onScreen = Math.abs(x) <= maxX && Math.abs(y) <= maxY;
        }
        if (!onScreen) {
            var left = camera.leftVector();
            var up = camera.upVector();
            x = -(to.x * left.x() + to.y * left.y() + to.z * left.z());
            y = -(to.x * up.x() + to.y * up.y() + to.z * up.z());
            if (Math.abs(x) + Math.abs(y) < 1e-6) y = 1; // directly behind
            double scale = Math.min(maxX / Math.abs(x), maxY / Math.abs(y));
            x *= scale;
            y *= scale;
        }
        int px = (int) (halfW + x), py = (int) (halfH + y), width = mc.font.width(label);
        g.pose().pushMatrix();
        g.pose().translate(px, py);
        g.pose().rotate((float) (Math.PI / 4));
        g.fill(-4, -4, 4, 4, 0xFF000000);
        g.fill(-3, -3, 3, 3, GOLD);
        g.pose().popMatrix();
        g.text(mc.font, label, Math.clamp(px - width / 2, 2, Math.max(2, g.guiWidth() - width - 2)), py + 7, GOLD, true);
    }
}
