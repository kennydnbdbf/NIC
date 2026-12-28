package snowrain.ui;

import dev.targethealth.client.Extras;
import dev.targethealth.client.gear.GearRules;
import java.util.function.IntPredicate;
import java.util.function.IntToDoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;

/** A smart loot click with a full inventory only puts your cheapest item in. Your next click then takes the best one out. */
public final class SwapLoot {
    private SwapLoot() { }

    /** The slot with the lowest price above zero, or -1. */
    static int cheapest(int from, int to, IntToDoubleFunction value, IntPredicate allowed) {
        int found = -1;
        for (int i = from; i < to; i++) {
            double v = value.applyAsDouble(i);
            if (v > 0 && (found < 0 || v < value.applyAsDouble(found)) && allowed.test(i)) found = i;
        }
        return found;
    }

    /** Smart loot found nothing that fits. True if this click put something in instead. */
    public static boolean start(Minecraft mc, ContainerScreen at) {
        if (!Extras.lootSwap) return false;
        ChestMenu menu = at.getMenu();
        int size = menu.getRowCount() * 9;
        int give = cheapest(size, size + 36, i -> Loot.value(menu.getSlot(i).getItem()), i -> {
            var slot = menu.getSlot(i);
            return slot.mayPickup(mc.player) && GearRules.spare(slot.getContainerSlot(), slot.getItem()) && !GearRules.locked(slot.getItem());
        });
        // The same score smart loot picks by, so the next click takes this one.
        IntToDoubleFunction score = i -> Loot.score(menu.getSlot(i).getItem(), Loot.minimum, Loot.takeCraftingMaterials);
        int take = Loot.best(size, score, i -> menu.getSlot(i).mayPickup(mc.player));
        if (give < 0 || take < 0 || score.applyAsDouble(take) <= Loot.value(menu.getSlot(give).getItem())) return false;
        String gone = menu.getSlot(give).getItem().getHoverName().getString(), got = menu.getSlot(take).getItem().getHoverName().getString();
        boolean room = false;
        for (int i = 0; i < size; i++) room |= !menu.getSlot(i).hasItem() && menu.getSlot(i).mayPlace(menu.getSlot(give).getItem());
        mc.gui.hud.setOverlayMessage(snowrain.ui.RavenWidget.LOOT.mark(Component.literal(room ? "NIC | Put in " + gone + ". Click again for " + got : "NIC | No empty slot in there to swap")), false);
        if (!room) return true;
        mc.gameMode.handleContainerInput(menu.containerId, give, 0, ContainerInput.QUICK_MOVE, mc.player);
        return true;
    }
}
