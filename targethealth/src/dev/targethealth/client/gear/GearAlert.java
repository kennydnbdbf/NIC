package dev.targethealth.client.gear;

import dev.targethealth.client.Extras;
import dev.targethealth.client.arena.ArenaAlerts;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import snowrain.ui.GearReader;
import snowrain.ui.GearTier;

/** Warns once when an enemy whose chestplate, leggings and boots are all rare or better comes close enough for the game to show them. */
public final class GearAlert implements ClientModInitializer {
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET); // helmets are cosmetic
    static final int AGAIN = 600; // ticks out of sight before the same player counts as new

    private final Map<UUID, Integer> seen = new HashMap<>();
    private Object level;
    private int ticks;

    @Override
    public void onInitializeClient() { ClientTickEvents.END_CLIENT_TICK.register(this::tick); }

    private void tick(Minecraft mc) {
        if (mc.level != level) {
            level = mc.level;
            seen.clear();
        }
        if (++ticks % 10 != 0 || mc.level == null || mc.player == null || !Extras.gearAlert || Extras.off(Extras.killArena)
                || !dev.targethealth.client.boss.BossMarkers.inDungeon()) return;
        for (Player p : mc.level.players()) {
            if (p == mc.player || p.getUUID().version() != 4 || p.isSpectator() || !p.isAlive() || ArenaAlerts.friend(mc.player, p)) continue;
            GearTier tier = lowest(ARMOR.stream().map(p::getItemBySlot).toList());
            if (tier != null && fresh(seen, p.getUUID(), ticks)) show(mc, p.getScoreboardName(), tier,
                    Math.round(mc.player.distanceTo(p)) + "m " + dev.targethealth.client.arena.FightAlert.way(mc.player.getYRot(), p.getX() - mc.player.getX(), p.getZ() - mc.player.getZ()));
        }
    }

    /** The worst piece when all are rare or better, otherwise null. */
    static GearTier lowest(List<ItemStack> armor) {
        GearTier worst = null;
        for (ItemStack stack : armor) {
            GearTier tier = stack.isEmpty() ? GearTier.COMMON : GearReader.tierOf(stack);
            if (tier.ordinal() < GearTier.RARE.ordinal()) return null;
            if (worst == null || tier.ordinal() < worst.ordinal()) worst = tier;
        }
        return worst;
    }

    /** True the first time, and again after they were gone for a while. */
    static boolean fresh(Map<UUID, Integer> seen, UUID id, int now) {
        Integer before = seen.put(id, now);
        return before == null || now - before > AGAIN;
    }

    public static void test() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) show(mc, "Test", GearTier.RARE, "24m ahead");
    }

    private static void show(Minecraft mc, String name, GearTier tier, String where) {
        String title = "FULL " + switch (tier) { case RARE -> "BLUE"; case EPIC -> "PURPLE"; default -> tier.name(); } + " NEARBY";
        int color = dev.targethealth.client.hud.PlayerGear.color(tier) & 0xFFFFFF;
        if (Extras.graphics && Extras.gearAlertTitle) {
            mc.gui.hud.setTimes(3, 40, 10);
            mc.gui.hud.setSubtitle(Component.literal(name + ", " + where));
            mc.gui.hud.setTitle(snowrain.ui.RavenWidget.GEAR.mark(Component.literal(title).withColor(color)));
        }
        mc.player.sendSystemMessage(Component.literal("[Gear] " + title + ": " + name + ", " + where).withColor(color));
        if (Extras.gearAlertSound) mc.player.playSound(SoundEvents.BELL_BLOCK, 1, 0.8f);
    }
}
