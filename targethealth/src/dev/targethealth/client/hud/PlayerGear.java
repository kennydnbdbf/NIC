package dev.targethealth.client.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import snowrain.ui.ClassDef;
import snowrain.ui.ClassIcons;
import snowrain.ui.GearReader;
import snowrain.ui.GearTier;
import snowrain.ui.NicExtras;

/** What a player wears, their class, and the rarity most of it has. Helmets are left out because they are cosmetic. */
public record PlayerGear(List<ItemStack> items, List<GearTier> tiers, GearTier most, ClassDef playerClass, long readAt) {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int STEP = 18;
    private static final Map<Player, PlayerGear> READ = new WeakHashMap<>();

    /** Read twice a second, since finding a rarity goes through the whole lore. */
    static PlayerGear of(Minecraft mc, Player p) {
        PlayerGear gear = READ.get(p);
        long now = Util.getMillis();
        if (gear != null && now - gear.readAt < 500) return gear;
        List<ItemStack> items = new ArrayList<>();
        List<GearTier> tiers = new ArrayList<>();
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = p.getItemBySlot(slot);
            if (stack.isEmpty() || !loot(stack)) continue;
            items.add(stack.copy());
            tiers.add(GearReader.tierOf(stack));
        }
        gear = new PlayerGear(items, tiers, most(tiers), NicExtras.classOf(mc, p), now);
        READ.put(p, gear);
        return gear;
    }

    /** Not a potion, bandage or compass someone happens to hold. */
    static boolean loot(ItemStack stack) {
        var model = stack.get(DataComponents.ITEM_MODEL);
        return model == null || !model.getPath().contains("consumables/") && !model.getPath().contains("gameplay/");
    }

    /** The most common rarity, the better one on a tie. Common without any gear. */
    static GearTier most(List<GearTier> tiers) {
        int[] count = new int[GearTier.values().length];
        for (GearTier t : tiers) count[t.ordinal()]++;
        int best = 0;
        for (int i = 1; i < count.length; i++) if (count[i] > 0 && count[i] >= count[best]) best = i;
        return GearTier.values()[best];
    }

    public static int color(GearTier tier) {
        return switch (tier) {
            case COMMON -> 0xFFA0A0A0;
            case UNCOMMON -> 0xFF3CC83C;
            case RARE -> 0xFF3C82F0;
            case EPIC -> 0xFFA83CF0;
            case LEGENDARY -> 0xFFFFAA00;
            case MYTHIC -> 0xFFFF55FF;
        };
    }

    /** One row of items, each underlined in its rarity's color. */
    void drawItems(GuiGraphicsExtractor g, int bottom) {
        int x = -(items.size() * STEP - 2) / 2;
        for (int i = 0; i < items.size(); i++, x += STEP) {
            g.item(items.get(i), x, bottom - 18);
            g.fill(x, bottom - 1, x + 16, bottom + 1, color(tiers.get(i)));
        }
    }

    /** Nothing while the class is unknown. */
    void drawClass(GuiGraphicsExtractor g, int right, int y) {
        if (playerClass == null) return;
        g.fill(right - ClassIcons.SIZE - 2, y - 1, right, y + ClassIcons.SIZE + 1, 0xC0000000);
        ClassIcons.draw(g, playerClass.name, right - ClassIcons.SIZE - 1, y, playerClass.argb());
    }
}
