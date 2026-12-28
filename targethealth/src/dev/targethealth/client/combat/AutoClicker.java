package dev.targethealth.client.combat;

import dev.targethealth.client.Extras;
import dev.targethealth.client.arena.ArenaAlerts;
import dev.targethealth.client.boss.BossMarkers;
import dev.targethealth.client.esp.MobEsp;
import java.lang.reflect.Method;
import java.util.Locale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.slf4j.LoggerFactory;

/**
 * Two features that attack each time the held weapon has recharged. The auto clicker does while you hold attack or its
 * own key. The triggerbot does by itself, while the crosshair is on an enemy.
 */
public final class AutoClicker implements ClientModInitializer {
    private static boolean on; // one of the two is active
    private static float at = 1; // the charge it attacks at
    private boolean running, keyWasDown;
    private Object level;
    private Method attack;

    @Override
    public void onInitializeClient() {
        try {
            // Called directly rather than queuing a key click: it then acts on the very hitResult checked below,
            // so the crosshair cannot move onto a block in between.
            attack = Minecraft.class.getDeclaredMethod("startAttack");
            attack.setAccessible(true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LoggerFactory.getLogger("targethealth").error("Auto clicker unavailable", e);
            return;
        }
        ClientTickEvents.START_CLIENT_TICK.register(this::tick);
    }

    /** Attacks per second. Includes the held item's modifiers, as synced to the player's attributes. */
    static double speed(Player player) {
        return player.getAttributeValue(Attributes.ATTACK_SPEED);
    }

    public static String status() {
        Player player = Minecraft.getInstance().player;
        return player == null ? "-" : String.format(Locale.ROOT, "%.1f/s", speed(player));
    }

    /** A living opponent or a Ravengard mob. Teammates, shopkeepers, doors and chests are not. */
    static boolean enemy(LocalPlayer self, Entity e) {
        if (e instanceof Player p)
            return p != self && p.isAlive() && !p.isSpectator() && p.getUUID().version() == 4 && !ArenaAlerts.friend(self, p);
        // Mobs are item displays that cannot be hit. What you hit is an invisible Interaction on or around them.
        if (!(e instanceof Interaction) || !e.isAlive()) return false;
        for (Entity part : e.getRootVehicle().getIndirectPassengers()) if (MobEsp.mobOf(part) != null) return true;
        return !e.level().getEntities(e, e.getBoundingBox().inflate(0.5), part -> MobEsp.mobOf(part) != null).isEmpty();
    }

    static boolean on() { return on; }

    /** Whether the shield should make way for a hit now. */
    static boolean wants(Minecraft mc) {
        return on && mc.player.getAttackStrengthScale(0) >= at
                && mc.hitResult instanceof EntityHitResult hit && enemy(mc.player, hit.getEntity());
    }

    /** ready covers everything about the player and the screen: nothing forbids attacking right now. */
    static boolean shouldFire(float charge, float threshold, boolean activated, boolean ready,
                              boolean onEntity, boolean onBlock, boolean targetOnly) {
        return activated && ready && !onBlock && (onEntity || !targetOnly) && charge >= threshold;
    }

    private void tick(Minecraft mc) {
        var player = mc.player;
        boolean keyDown = Extras.clickerKey != 0 && com.mojang.blaze3d.platform.InputConstants.isKeyDown(Extras.clickerKey);
        boolean pressed = keyDown && !keyWasDown;
        keyWasDown = keyDown;
        boolean toggleMode = !Extras.clickerHold && Extras.clickerKey != 0;
        if (level != mc.level || player == null || !player.isAlive() || !Extras.clicker || !toggleMode) running = false;
        level = mc.level;
        on = false;
        if (player == null || mc.level == null || !Extras.clicker && !Extras.triggerbot) return;

        boolean noScreen = mc.gui.screen() == null && mc.gui.overlay() == null;
        if (Extras.clicker && toggleMode && pressed && noScreen && player.isAlive()) {
            running = !running;
            player.sendOverlayMessage(snowrain.ui.RavenWidget.CLICK.mark(Component.literal("Auto clicker " + (running ? "on" : "off"))));
        }

        boolean clicker = Extras.clicker && !Extras.off(Extras.killClicker)
                && (toggleMode ? running : Extras.clickerKey != 0 ? keyDown : mc.options.keyAttack.isDown());
        boolean trigger = Extras.triggerbot && !Extras.off(Extras.killTrigger) && BossMarkers.inDungeon();
        float clickAt = Extras.clickerCharge / 100f, triggerAt = Extras.triggerCharge / 100f;
        on = clicker || trigger;
        at = clicker && trigger ? Math.min(clickAt, triggerAt) : clicker ? clickAt : triggerAt;
        boolean onEntity = mc.hitResult instanceof EntityHitResult;
        boolean onEnemy = mc.hitResult instanceof EntityHitResult hit && enemy(player, hit.getEntity());
        boolean ready = noScreen && mc.isWindowActive() && player.isAlive() && !player.isSpectator()
                && !player.isUsingItem() && mc.hitResult != null && onEntity == onEnemy && snowrain.ui.NicExtras.inRavengard();
        boolean onBlock = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;
        float charge = player.getAttackStrengthScale(0);
        if (!shouldFire(charge, clickAt, clicker, ready, onEnemy, onBlock, Extras.clickerTargetOnly)
                && !shouldFire(charge, triggerAt, trigger, ready, onEnemy, onBlock, true)) return;
        try {
            attack.invoke(mc);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Auto clicker attack failed", e);
        }
    }
}
