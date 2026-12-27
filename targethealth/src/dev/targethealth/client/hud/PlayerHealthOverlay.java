package dev.targethealth.client.hud;

import dev.targethealth.client.Extras;
import dev.targethealth.client.TargetHealthFeature;
import dev.targethealth.client.config.HudConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import snowrain.ui.NicExtras;

/** Health bar above every visible player, with gear and class above every player the ESP reaches. Draws its own overlay, so it does not depend on name tags. */
public final class PlayerHealthOverlay implements ClientModInitializer, HudElement {
    private static final Logger LOGGER = LoggerFactory.getLogger("targethealth");
    private static final double RANGE = 64, SNEAK_RANGE = 32;
    private static final int HALF_WIDTH = 20;

    private String lastReport = "";
    private long nextReportMs;

    @Override
    public void onInitializeClient() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath("targethealth", "player_health"), this);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer self = mc.player;
        HudConfig config = TargetHealthFeature.config();
        boolean hp = Extras.playerHp && !Extras.hidden(Extras.killHp), esp = Extras.playerGear && !Extras.hidden(Extras.killEsp);
        if (!hp && !esp || self == null || mc.level == null
                || !dev.targethealth.client.boss.BossMarkers.inDungeon()) return;

        Camera camera = mc.gameRenderer.mainCamera();
        float partialTick = delta.getGameTimeDeltaPartialTick(true);
        int others = 0, npc = 0, unseen = 0, far = 0, blocked = 0, shown = 0;
        for (Player p : mc.level.players()) {
            if (p == self || p == mc.getCameraEntity()) continue;
            others++;
            if (p.getUUID().version() != 4) { npc++; continue; } // server-made NPCs
            boolean gear = esp && NicExtras.inEsp(self, p); // also through walls
            if (!gear && p.isInvisibleTo(self) || p.isSpectator() || !p.isAlive()) { unseen++; continue; }
            double range = p.isDiscrete() ? SNEAK_RANGE : RANGE;
            if (!gear && self.distanceToSqr(p) > range * range) { far++; continue; }
            if (!gear && !canSee(self, p)) { blocked++; continue; }
            if (!gear && !hp) continue;
            shown++;
            draw(g, mc, camera, config, null, hp, gear ? PlayerGear.of(mc, p) : null, p.getHealth(), p.getMaxHealth(), p.getPosition(partialTick).add(0, p.getBbHeight() + 0.35, 0));
        }
        report("others=" + others + " shown=" + shown + " npc=" + npc + " unseen=" + unseen + " far=" + far + " blocked=" + blocked);
    }

    /** Head or chest in plain sight; barriers and glass do not count as cover. */
    public static boolean canSee(LocalPlayer self, Entity p) {
        return self.hasLineOfSight(p, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p.getEyeY())
                || self.hasLineOfSight(p, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p.getY() + p.getBbHeight() * 0.5);
    }

    /** The bar itself, also used for mobs, which get their name on top. */
    public static void draw(GuiGraphicsExtractor g, Minecraft mc, Camera camera, HudConfig config, String name, float health, float max, Vec3 pos) {
        draw(g, mc, camera, config, name, true, null, health, max, pos);
    }

    private static void draw(GuiGraphicsExtractor g, Minecraft mc, Camera camera, HudConfig config, String name, boolean hp, PlayerGear gear, float health, float max, Vec3 pos) {
        Vec3 to = pos.subtract(camera.position());
        var f = camera.forwardVector();
        if (to.x * f.x() + to.y * f.y() + to.z * f.z() <= 0.05) return; // behind the camera
        Vec3 ndc = mc.gameRenderer.projectPointToScreen(pos);
        float x = (float) ((ndc.x + 1) / 2 * g.guiWidth());
        float y = (float) ((1 - ndc.y) / 2 * g.guiHeight());

        float fraction = Math.clamp(health / Math.max(1f, max), 0f, 1f);
        int color = 0xFF000000 | HealthFormat.barColor(config, fraction);
        String text = HealthFormat.hp(health) + " \u2764";
        float scale = (float) Math.clamp(10 / Math.max(1, to.length()), 0.6, 1.25);

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        if (hp) {
            if (Extras.hpBar) {
            g.fill(-HALF_WIDTH - 1, -6, HALF_WIDTH + 1, 0, 0xFF000000 | config.frameColor);
            g.fill(-HALF_WIDTH, -5, HALF_WIDTH, -1, 0xFF000000 | config.emptyColor);
            g.fill(-HALF_WIDTH, -5, -HALF_WIDTH + Math.round(2 * HALF_WIDTH * fraction), -1, gear == null || !Extras.gearColor ? color : PlayerGear.color(gear.most()));
            }
            if (Extras.hpText) g.text(mc.font, text, -mc.font.width(text) / 2, -16, color, true);
        }
        if (gear != null) {
            if (Extras.gearItems) gear.drawItems(g, -20);
            if (Extras.gearClass) gear.drawClass(g, -HALF_WIDTH - 2, -7);
        }
        if (name != null) g.text(mc.font, name, -mc.font.width(name) / 2, -26, 0xFFFFFFFF, true);
        g.pose().popMatrix();
    }

    /** One log line when the counts change, at most every 10 seconds. */
    private void report(String line) {
        long now = Util.getMillis();
        if (now < nextReportMs || line.equals(lastReport)) return;
        nextReportMs = now + 10_000;
        lastReport = line;
        LOGGER.info("Player health overlay: {}", line);
    }
}