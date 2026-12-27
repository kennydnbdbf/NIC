package dev.targethealth.client.gear;

import dev.targethealth.client.Extras;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** Which inventory items the auto-add buttons may select. A wrong pick costs the player gear, so anything unknown is not eligible. */
public final class GearRules {
    public enum Mode { SALVAGE, SELL }

    /** What an item's own data says. type is the model folder, such as weapons. rarity is null when unclear, classes is empty when the item names no class limit. */
    record Gear(String type, String name, String rarity, boolean trinket, boolean blueprint, Set<String> classes) { }

    private GearRules() { }

    /** Why gear can't be judged right now, short text for a button/message, or null when all data is there. */
    public static String problem(Minecraft mc, Mode mode) {
        // An empty stack is never blocked, so this is only true when the check itself fails.
        if (RavenData.blocked(ItemStack.EMPTY)) return "Ravengard Plus' blocked items can't be read";
        if (!RavenData.hasUtils()) return "RavenUtils is not installed";
        List<RavenData.Recipe> recipes = RavenData.recipes();
        if (recipes == null) return "This RavenUtils version isn't supported";
        if (recipes.isEmpty()) return "Open Crafting until RavenUtils has all recipes";
        return RavenData.playerClass(mc) == null ? "Your class isn't in the tab list" : null;
    }

    /** Fresh check of one slot of the open menu. Never throws. */
    public static boolean eligible(Minecraft mc, Slot slot, Mode mode) {
        try {
            if (!(slot.container instanceof Inventory)) return false;
            ItemStack stack = slot.getItem();
            Gear gear = read(stack);
            if (gear == null) return false;
            if (Extras.keepReforged && stack.getHoverName().getString().indexOf('\u2B50') >= 0) return false; // the star means 1.01x to 1.2x stats
            if (mode == Mode.SELL && !gear.trinket && !green(gear) && RavenData.needed(stack)) return false;
            return allowed(slot.getContainerSlot(), gear, RavenData.blocked(stack), RavenData.recipes(),
                    RavenData.playerClass(mc), keep(), Extras.keepAnyClass, mode);
        } catch (LinkageError | RuntimeException e) {
            LoggerFactory.getLogger("targethealth").warn("Could not judge an item, leaving it alone", e);
            return false;
        }
    }

    /** Whether loot may push this out of the inventory: not what is worn, healing, or a weapon in the hotbar. */
    public static boolean spare(int slot, ItemStack stack) {
        var model = stack.get(DataComponents.ITEM_MODEL);
        var lore = stack.get(DataComponents.LORE);
        if (model == null || lore == null || !bag(slot) && (slot < 0 || slot > 7 || model.getPath().contains("weapons/"))) return false; // 8 is the compass
        return lore.lines().stream().map(line -> line.getString()).noneMatch(line -> line.contains("Heals") && line.contains("HP"));
    }

    /** Locked in Ravengard Plus, or ignored in its replacement hints. */
    public static boolean locked(ItemStack stack) { return RavenData.blocked(stack) || RavenData.ignored(stack); }

    /** The friends' classes to keep blues for. */
    static Set<String> keep() {
        Set<String> keep = new HashSet<>();
        if (Extras.keepKnight) keep.add("knight");
        if (Extras.keepSorcerer) keep.add("sorcerer");
        if (Extras.keepShaman) keep.add("shaman");
        return keep;
    }

    /** 0-8 is the hotbar, 9-12 are Ravengard's worn amulet, earring, belt and ring, 36+ armor and offhand. */
    private static boolean bag(int slot) { return slot >= 13 && slot <= 35; }

    /** Greens are sold whatever their class. Materials and furniture can be green too, those are no gear. */
    private static boolean green(Gear gear) {
        return "UNCOMMON".equals(gear.rarity) && Set.of("weapons", "armor", "accessories").contains(gear.type);
    }

    /** recipes is null or empty while unknown, playerClass null. keep holds the friends' classes. */
    static boolean allowed(int slot, Gear gear, boolean blocked, List<RavenData.Recipe> recipes, String playerClass,
                           Set<String> keep, boolean keepAnyClass, Mode mode) {
        boolean hotbar = slot >= 0 && slot <= 8;
        if (!bag(slot) && !hotbar || gear == null || gear.blueprint || blocked) return false;
        if (gear.trinket) return mode == Mode.SELL;
        if (hotbar && (gear.type.equals("weapons") || !green(gear))) return false; // the weapon in use is there
        if (green(gear)) return mode == Mode.SELL;
        if (!"RARE".equals(gear.rarity) || recipes == null || playerClass == null) return false;

        List<RavenData.Recipe> own = recipes.stream()
                .filter(r -> r.rarity().equals("RARE") && r.name().equalsIgnoreCase(gear.name)).toList();
        if (own.isEmpty()) return false;
        Set<String> materials = own.getFirst().costs();
        if (materials.isEmpty() || own.stream().anyMatch(r -> !r.costs().equals(materials))) return false;

        // The item's own class line decides. Without one its recipes do, and one of those without a limit means any class.
        boolean anyClass = gear.classes.isEmpty() && own.stream().anyMatch(r -> r.classes().isEmpty());
        boolean friends = gear.classes.isEmpty()
                ? own.stream().anyMatch(r -> !Collections.disjoint(r.classes(), keep))
                : !Collections.disjoint(gear.classes, keep);
        if (friends || anyClass && keepAnyClass && !keep.isEmpty()) return false;

        boolean useful = recipes.stream().anyMatch(r -> (r.classes().isEmpty() || r.classes().contains(playerClass))
                && !Collections.disjoint(r.costs(), materials));
        return useful == (mode == Mode.SALVAGE);
    }

    /** Null when this is no Ravengard gear or trinket, or has no lore to tell a blueprint by. */
    static Gear read(ItemStack stack) {
        if (stack.isEmpty()) return null;
        var model = stack.get(DataComponents.ITEM_MODEL);
        var lore = stack.get(DataComponents.LORE);
        if (model == null || !model.getNamespace().equals("hypixel_ravengard") || !model.getPath().startsWith("item/") || model.getPath().contains("/consumables/") // potions and keys are no gear
                || lore == null || lore.lines().isEmpty()) return null;

        List<String> lines = lore.lines().stream().map(line -> plain(line.getString())).toList();
        boolean trinket = model.getPath().startsWith("item/gameplay/trinkets/");
        Set<String> rarities = new HashSet<>(), classes = new HashSet<>();
        for (String line : lines) {
            classes.addAll(classLine(line));
            for (char c : line.toCharArray()) {
                String rarity = rarity(c);
                if (rarity == null) continue;
                rarities.add(rarity);
                trinket |= line.indexOf('\uE21B') >= 0; // the pack's trinket tag
            }
        }
        // RavenUtils' recipe names never have the star of a reforged item.
        String name = plain(stack.getHoverName().getString()).replaceAll("[\\s\u2B50\uFE0F]+$", "");
        return new Gear(model.getPath().split("/")[1], name, rarities.size() == 1 ? rarities.iterator().next() : null, trinket,
                lines.getFirst().contains("Blueprint"), classes);
    }

    private static String plain(String text) { return text.replaceAll("\u00A7.", "").strip(); }

    private static String rarity(char glyph) {
        return switch (glyph) {
            case '\uE203' -> "COMMON";
            case '\uE21C' -> "UNCOMMON";
            case '\uE218' -> "RARE";
            case '\uE208' -> "EPIC";
            case '\uE211' -> "LEGENDARY";
            default -> null;
        };
    }

    /** The classes of a line that has nothing but class glyphs and spaces, otherwise empty. */
    private static Set<String> classLine(String line) {
        Set<String> classes = new HashSet<>();
        for (char c : line.toCharArray()) {
            if (Character.isWhitespace(c)) continue;
            String name = RavenData.classOf(c);
            if (name == null) return Set.of();
            classes.add(name);
        }
        return classes;
    }
}
