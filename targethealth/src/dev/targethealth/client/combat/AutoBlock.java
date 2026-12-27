package dev.targethealth.client.combat;

import dev.targethealth.client.Extras;
import dev.targethealth.client.arena.ArenaAlerts;
import dev.targethealth.client.esp.MobEsp;
import dev.targethealth.client.gear.RavenData;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Raises a Knight's shield while a player or mob attacks from the front. */
public final class AutoBlock implements ClientModInitializer {
    private static final int HOLD = 30; // ticks the shield stays up after the last sign of an attack
    private static final double REACH = 6;
    private static final double MOB_REACH = 3.5; // mobs never show a swing, so one this close counts as attacking
    private static final double SHOT = 24; // how far a hit without a known attacker may have come from

    private boolean holding; // the use key is down because of us
    private int left, lastHurt, wait;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(this::tick);
    }

    /** facing: how directly it looks at you, front: how directly you look at it, both from -1 to 1. */
    static boolean attack(double distance, double facing, double front, boolean swinging, boolean hitYou) {
        // A shield only stops what comes from the front.
        return front > 0 && (hitYou || swinging && distance <= REACH && facing > 0.7);
    }

    public static String status() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return "-";
        String playerClass = RavenData.playerClass(mc);
        return playerClass != null && !playerClass.equals("knight") ? "Not a Knight" : shield(mc.player) == null ? "No shield" : "Ready";
    }

    /** The hand with something that can block now, or null. */
    private static InteractionHand shield(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            var stack = player.getItemInHand(hand);
            var model = stack.get(DataComponents.ITEM_MODEL);
            boolean unusable = model != null && model.getPath().endsWith("_greyed");
            boolean shield = stack.has(DataComponents.BLOCKS_ATTACKS) || model != null && model.getPath().contains("weapons/shields/");
            if (shield && !unusable && !player.getCooldowns().isOnCooldown(stack)) return hand;
        }
        return null;
    }

    private void tick(Minecraft mc) {
        LocalPlayer self = mc.player;
        if (self == null || mc.level == null || mc.gameMode == null) {
            if (holding) key(mc, false);
            holding = false;
            left = lastHurt = 0;
            return;
        }
        boolean hurt = self.hurtTime > lastHurt;
        lastHurt = self.hurtTime;
        boolean may = Extras.autoBlock && !Extras.off(Extras.killBlock) && snowrain.ui.NicExtras.inRavengard()
                && mc.isWindowActive() && mc.gui.screen() == null && mc.gui.overlay() == null && self.isAlive() && !self.isSpectator();
        if (!may) left = 0;
        else if (attacked(mc, self, hurt)) left = HOLD;
        else if (left > 0) left--;

        // Your own attack wins, otherwise you could not hit back. The auto clicker only needs the moments its weapon is charged.
        boolean want = left > 0 && self.experienceProgress > 0 && !AutoClicker.wants(mc) && (AutoClicker.on() || !mc.options.keyAttack.isDown());
        if (holding && (!want || !self.isUsingItem())) {
            holding = false;
            if (!mc.mouseHandler.isRightPressed()) { // otherwise you are holding it yourself by now
                key(mc, false);
                // Now, not later this tick: the game drops attack clicks made while an item is in use.
                if (self.isUsingItem()) mc.gameMode.releaseUsingItem(self);
            }
        }
        if (wait > 0) wait--;
        // The XP bar is your stamina. Starting needs a bit more than keeping it up, or the shield would flicker at zero.
        if (!want || holding || wait > 0 || self.experienceProgress < 0.1f || self.isUsingItem() || mc.options.keyUse.isDown()) return;
        InteractionHand hand = shield(self);
        String playerClass = RavenData.playerClass(mc);
        // An unreadable class is fine: a shield your class cannot use is greyed out, which shield() skips.
        if (hand == null || playerClass != null && !playerClass.equals("knight")) return;
        // Used directly: a pressed use key would first open a door or use what is in the main hand.
        mc.gameMode.useItem(self, hand);
        wait = 5; // never asks the server every tick, also when it refuses
        if (!self.isUsingItem()) return;
        key(mc, true); // the game lowers the shield as soon as this key is up
        holding = true;
    }

    private static void key(Minecraft mc, boolean down) {
        // With the toggle option, pressing flips the key and letting go does nothing.
        if (mc.options.keyUse.isDown() != down) mc.options.keyUse.setDown(down || mc.options.toggleUse().get());
    }

    private static boolean attacked(Minecraft mc, LocalPlayer self, boolean hurt) {
        var source = hurt ? self.getLastDamageSource() : null;
        Entity attacker = source == null ? null : source.getEntity();
        if (attacker != null && attacker != self && attack(0, 1, front(self, attacker), false, true)) return true;
        boolean unknown = hurt && attacker == null; // then whoever is in front of you did it
        for (Entity e : mc.level.getEntities(self, self.getBoundingBox().inflate(unknown ? SHOT : REACH))) {
            double distance = self.distanceTo(e);
            if (e instanceof Player p) {
                if (AutoClicker.enemy(self, p) && attack(distance, front(p, self), front(self, p), p.isSwinging(), unknown)) return true;
            } else if (MobEsp.mobOf(e) != null && attack(distance, 1, front(self, e), distance <= MOB_REACH, unknown)) return true;
        }
        return false;
    }

    /** How directly from looks towards to, height left out. */
    private static double front(Entity from, Entity to) {
        Vec3 way = to.position().subtract(from.position()).multiply(1, 0, 1).normalize();
        return Vec3.directionFromRotation(0, from.getYHeadRot()).dot(way);
    }
}
