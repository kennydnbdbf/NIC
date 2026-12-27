package com.ravenutils.crafting;
import java.util.List;
import net.minecraft.world.item.ItemStack;
public record CraftingRecipe(String key, String name, ItemStack icon, String rarity,
                             List<Cost> costs, List<String> classes) {
    public record Cost(String name) {}
}
