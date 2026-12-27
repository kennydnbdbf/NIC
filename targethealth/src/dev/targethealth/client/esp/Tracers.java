package dev.targethealth.client.esp;

import com.mojang.math.Transformation;
import dev.targethealth.client.Extras;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import snowrain.ui.NicExtras;
import snowrain.ui.Targets;

/** Lines from the crosshair to whatever the ESPs highlight, in the ESP's colour. */
public final class Tracers implements ClientModInitializer, HudElement {
    private static final int ALPHA = 0xB3000000; // 70%

    /** One line: all the parts of one mob, chest or player. */
    private record Target(List<Entity> parts, int color) { }

    private List<Target> targets = List.of();
    private ClientLevel level;
    private int ticks;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath("targethealth", "tracers"), this);
    }

    private void tick(Minecraft mc) {
        if (mc.level != level) {
            level = mc.level;
            targets = List.of();
            ticks = 0;
        }
        if (ticks++ % 2 != 0) return;
        if (!active(mc) || Extras.off(Extras.killEsp)) {
            targets = List.of();
            return;
        }
        Map<Integer, Target> found = new LinkedHashMap<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player) continue;
            int color = colorOf(e);
            if (color != 0) found.computeIfAbsent(e.getRootVehicle().getId(),
                    id -> new Target(new ArrayList<>(), color)).parts().add(e);
        }
        targets = List.copyOf(found.values());
    }

    private static int colorOf(Entity e) {
        int mob = Extras.tracerMobs ? MobEsp.color(e) : 0;
        if (mob != 0) return mob;
        boolean wanted = Targets.chest(e) ? Extras.tracerChests
                : e instanceof Player p && p.getUUID().version() == 4 && Extras.tracerPlayers;
        return wanted ? Targets.color(e) : 0;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level || !active(mc) || Extras.off(Extras.killEsp)) return;
        float partialTick = delta.getGameTimeDeltaPartialTick(true);
        for (Target t : targets) {
            Vec3 sum = Vec3.ZERO;
            int n = 0;
            for (Entity e : t.parts()) {
                if (e.isRemoved()) continue;
                sum = sum.add(middle(e, partialTick));
                n++;
            }
            if (n > 0) draw(g, mc, sum.scale(1.0 / n), t.color());
        }
    }

    /** Where the entity is seen. Displays have no height, their model is offset by the transformation. */
    private static Vec3 middle(Entity e, float partialTick) {
        Vec3 at = e.getPosition(partialTick);
        if (!(e instanceof Display display)) return at.add(0, e.getBbHeight() / 2, 0);
        var state = display.renderState();
        if (state == null) return at;
        Transformation t = state.transformation().get(1);
        Vector3fc offset = t.translation();
        return at.add(offset.x(), offset.y(), offset.z());
    }

    /** A rare creature's tracer. Call from any HudElement render. */
    public static void line(GuiGraphicsExtractor g, Minecraft mc, Vec3 worldPos, int argb) {
        if (Extras.tracerRare && active(mc)) draw(g, mc, worldPos, argb);
    }

    private static boolean active(Minecraft mc) {
        return !Extras.off(Extras.killTracers) && !mc.gui.hud.isHidden() && mc.level != null && mc.player != null
                && NicExtras.inRavengard();
    }

    private static void draw(GuiGraphicsExtractor g, Minecraft mc, Vec3 pos, int argb) {
        double range = Extras.tracerRange;
        if (mc.player.position().distanceToSqr(pos) > range * range) return;
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 to = pos.subtract(camera.position());
        var f = camera.forwardVector();
        boolean behind = to.x * f.x() + to.y * f.y() + to.z * f.z() <= 0;
        Vec3 ndc = mc.gameRenderer.projectPointToScreen(pos);
        double w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        double[] end = end(cx, cy, (ndc.x + 1) / 2 * w, (1 - ndc.y) / 2 * h, behind, w, h);
        double dx = end[0] - cx, dy = end[1] - cy;

        g.pose().pushMatrix();
        g.pose().translate((float) cx, (float) cy);
        g.pose().rotate((float) Math.atan2(dy, dx));
        g.pose().scale(0.25f, 0.25f); // quarter pixels, so the line is 1.25 px thick
        g.fill(0, -2, (int) Math.round(Math.hypot(dx, dy) * 4), 3, argb & 0xFFFFFF | ALPHA);
        g.pose().popMatrix();
    }

    /**
     * Where the line from (cx, cy) ends, as {x, y}: the projected point if it is on screen, else the screen edge
     * on the way to it. A point behind the camera projects mirrored, so its direction is flipped and it always
     * runs to the edge; straight behind goes down.
     */
    static double[] end(double cx, double cy, double px, double py, boolean behind, double width, double height) {
        double dx = behind ? cx - px : px - cx, dy = behind ? cy - py : py - cy;
        if (!Double.isFinite(dx) || !Double.isFinite(dy) || behind && Math.abs(dx) < 1e-6 && Math.abs(dy) < 1e-6) {
            dx = 0;
            dy = 1;
            behind = true;
        }
        double tx = dx > 0 ? (width - cx) / dx : dx < 0 ? -cx / dx : Double.POSITIVE_INFINITY;
        double ty = dy > 0 ? (height - cy) / dy : dy < 0 ? -cy / dy : Double.POSITIVE_INFINITY;
        double edge = Math.min(tx, ty);
        double t = behind ? edge : Math.min(1, edge);
        return Double.isFinite(t) ? new double[] {cx + dx * t, cy + dy * t} : new double[] {cx, cy};
    }
}
