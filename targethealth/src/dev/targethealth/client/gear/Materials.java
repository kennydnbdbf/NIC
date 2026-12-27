package dev.targethealth.client.gear;

import com.ravenutils.crafting.CraftingCatalog;
import com.ravenutils.crafting.CraftingRecipe;
import com.seniors.ravengardplus.client.salvage.SalvageAdvisor;
import com.seniors.ravengardplus.client.wiki.ItemWiki;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import snowrain.ui.GearReader;
import snowrain.ui.Hd;

/** Which items salvage into which crafting materials, and how many materials you have. */
public final class Materials {
    /** One item. gives is material name to amount, 0 while the amount is unknown. rarity is COMMON to MYTHIC or null. Empty classes means any class. */
    public record Source(String id, String name, ItemStack icon, String rarity, Map<String, Integer> gives, Set<String> classes) { }
    /** What an item id is called and looks like. */
    record Info(String name, ItemStack icon, String rarity, Set<String> classes) { }

    /** Materials picked in the finder, by name. The salvage menu's Add wanted uses them too. */
    public static final Set<String> WANTED = new LinkedHashSet<>();

    private static final boolean PLUS = exists("com.seniors.ravengardplus.client.salvage.SalvageAdvisor");
    private static final boolean UTILS = exists("com.ravenutils.crafting.CraftingCatalog");

    private static long checked;
    private static Map<String, Map<String, Integer>> salvage = Map.of();
    private static List<?> wiki = List.of(), recipes = List.of();
    private static List<Source> sources = List.of();
    private static List<String> names = List.of();
    private static final Map<String, Source> byName = new HashMap<>(); // lowercase, RavenUtils' items only
    // What you carry, by item id and by lowercase name.
    private static final Map<String, Integer> idCounts = new HashMap<>(), nameCounts = new HashMap<>(), have = new HashMap<>();
    private static final Map<String, ItemStack> icons = new HashMap<>();
    private static final Set<String> noIcon = new HashSet<>();

    private Materials() { }

    /** Lets Ravengard Plus load its lists when they are old. It decides itself whether that is due. */
    public static void refresh() {
        checked = 0;
        noIcon.clear();
        if (PLUS) {
            try { Plus.refreshSalvage(); } catch (LinkageError | RuntimeException e) { /* incompatible */ }
            try { ItemWiki.refresh(); } catch (LinkageError | RuntimeException e) { /* incompatible */ }
        }
    }

    public static boolean hasPlus() { return PLUS; }
    public static boolean hasUtils() { return UTILS; }

    public static boolean loading() {
        if (PLUS) try {
            return Plus.loading();
        } catch (LinkageError | RuntimeException e) { /* incompatible */ }
        return false;
    }

    public static List<String> names() { update(); return names; }
    public static List<Source> sources() { update(); return sources; }

    public static Map<String, Integer> gives(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return Map.of();
        update();
        String id = id(stack);
        Map<String, Integer> known = id == null ? null : salvage.get(id);
        if (known != null) return known;
        Source source = byName.get(key(name(stack)));
        return source == null ? Map.of() : source.gives;
    }

    public static int have(String material) {
        update();
        return have.computeIfAbsent(key(material), k -> {
            // RavenUtils also knows what the crafting menu said, but that can be older than your inventory.
            int carried = nameCounts.getOrDefault(k, 0);
            if (UTILS) try {
                return Math.max(carried, Utils.have(material));
            } catch (LinkageError | RuntimeException e) { /* incompatible */ }
            return carried;
        });
    }

    /** How many of this item you carry. */
    public static int owned(Source source) {
        update();
        Integer count = idCounts.get(source.id);
        return count != null ? count : nameCounts.getOrDefault(key(source.name), 0);
    }

    public static ItemStack icon(String material) {
        update();
        String k = key(material);
        ItemStack found = icons.get(k);
        if (found != null) return found;
        if (UTILS && !noIcon.contains(k)) try {
            ItemStack stack = Utils.icon(material);
            if (stack != null && !stack.isEmpty()) {
                icons.put(k, stack);
                return stack;
            }
        } catch (LinkageError | RuntimeException e) { /* incompatible */ }
        noIcon.add(k);
        return ItemStack.EMPTY;
    }

    private static void update() {
        long now = System.currentTimeMillis();
        if (Math.abs(now - checked) < 1000) return;
        checked = now;
        carried();
        Map<String, Map<String, Integer>> newSalvage = salvage;
        List<?> newWiki = wiki, newRecipes = recipes;
        if (PLUS) {
            try { newSalvage = merge(Plus.map(Plus.RESULTS), Plus.map(Plus.LEARNED)); } catch (LinkageError | RuntimeException e) { /* incompatible */ }
            try { newWiki = ItemWiki.items(); } catch (LinkageError | RuntimeException e) { /* incompatible */ }
        }
        if (UTILS) try { newRecipes = CraftingCatalog.all(); } catch (LinkageError | RuntimeException e) { /* incompatible */ }
        if (newSalvage.equals(salvage) && newWiki.equals(wiki) && newRecipes.equals(recipes)) return;
        salvage = newSalvage;
        wiki = newWiki;
        recipes = newRecipes;
        Map<String, Info> infos = Map.of();
        List<Source> others = List.of();
        if (PLUS) try { infos = Plus.infos(); } catch (LinkageError | RuntimeException e) { /* names come from the ids */ }
        if (UTILS) try { others = Utils.sources(); } catch (LinkageError | RuntimeException e) { /* incompatible */ }
        sources = build(salvage, infos, others);
        names = sources.stream().flatMap(s -> s.gives.keySet().stream()).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
        byName.clear();
        for (Source s : others) byName.putIfAbsent(key(s.name), s);
    }

    /** What the player salvaged themselves goes over the shared list. */
    static Map<String, Map<String, Integer>> merge(Map<String, Map<String, Integer>> results, Map<String, Map<String, Integer>> learned) {
        Map<String, Map<String, Integer>> all = new HashMap<>(results);
        all.putAll(learned);
        return all;
    }

    /** others (RavenUtils' recipes) only fill in items that salvage has nothing about. One spelling for each material. */
    static List<Source> build(Map<String, Map<String, Integer>> salvage, Map<String, Info> infos, List<Source> others) {
        Map<String, String> spelling = new HashMap<>();
        Set<String> known = new HashSet<>();
        List<Source> all = new ArrayList<>();
        new TreeMap<>(salvage).forEach((id, gives) -> {
            Info info = infos.get(id);
            if (info == null) info = new Info(words(id), ItemStack.EMPTY, null, Set.of());
            known.add(key(info.name));
            if (!gives.isEmpty()) all.add(new Source(id, info.name, info.icon, info.rarity, spelled(gives, spelling), info.classes));
        });
        for (Source s : others) if (!s.gives.isEmpty() && !known.contains(key(s.name)))
            all.add(new Source(s.id, s.name, s.icon, s.rarity, spelled(s.gives, spelling), s.classes));
        return List.copyOf(all);
    }

    private static Map<String, Integer> spelled(Map<String, Integer> gives, Map<String, String> spelling) {
        Map<String, Integer> out = new TreeMap<>();
        gives.forEach((material, amount) -> out.merge(spelling.computeIfAbsent(key(material), k -> material.strip()), amount, Integer::sum));
        return out;
    }

    /** DARK_STEEL_SWORD to Dark Steel Sword. */
    static String words(String id) {
        return java.util.Arrays.stream(id.substring(id.indexOf(':') + 1).split("[_ ]+")).filter(w -> !w.isEmpty())
                .map(w -> w.substring(0, 1).toUpperCase(Locale.ROOT) + w.substring(1).toLowerCase(Locale.ROOT)).collect(Collectors.joining(" "));
    }

    private static void carried() {
        idCounts.clear();
        nameCounts.clear();
        have.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) return;
        for (ItemStack stack : mc.player.getInventory()) {
            if (stack.isEmpty()) continue;
            String id = id(stack);
            if (id != null) idCounts.merge(id, stack.getCount(), Integer::sum);
            nameCounts.merge(key(name(stack)), stack.getCount(), Integer::sum);
            remember(stack);
        }
    }

    /** Only real crafting materials, so that a menu button with the same name is never used. */
    private static void remember(ItemStack stack) {
        var model = stack.get(DataComponents.ITEM_MODEL);
        if (model != null && model.getNamespace().equals("hypixel_ravengard") && model.getPath().contains("crafting/")) icons.putIfAbsent(key(name(stack)), stack.copyWithCount(1));
    }

    private static String id(ItemStack stack) {
        if (PLUS) try {
            return SalvageAdvisor.itemId(stack);
        } catch (LinkageError | RuntimeException e) { /* incompatible */ }
        return null;
    }

    private static String name(ItemStack stack) { return Hd.clean(stack.getHoverName().getString()).strip(); }

    private static String key(String name) { return name.strip().toLowerCase(Locale.ROOT); }

    private static Set<String> lower(Collection<String> names) { return names.stream().map(Materials::key).collect(Collectors.toUnmodifiableSet()); }

    private static boolean exists(String name) {
        try {
            Class.forName(name, false, Materials.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    // In classes of their own, so the other mods' classes are only looked up inside the try blocks above.
    private static final class Plus {
        static final Field RESULTS = field("results"), LEARNED = field("learned"), LOADING = field("loading");
        private static final Method REFRESH;

        static {
            try {
                REFRESH = SalvageAdvisor.class.getDeclaredMethod("refresh");
                REFRESH.setAccessible(true);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        private static Field field(String name) {
            try {
                Field f = SalvageAdvisor.class.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        @SuppressWarnings("unchecked")
        static Map<String, Map<String, Integer>> map(Field f) {
            try {
                return Map.copyOf((Map<String, Map<String, Integer>>) f.get(null));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        static void refreshSalvage() {
            try {
                REFRESH.invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        static boolean loading() {
            try {
                return LOADING.getBoolean(null) || ItemWiki.isLoading();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        static Map<String, Info> infos() {
            Map<String, Info> out = new HashMap<>();
            for (ItemWiki.WikiItem item : ItemWiki.items()) {
                ItemStack stack = item.item().stack();
                if (stack.isEmpty()) continue;
                remember(stack);
                String id = SalvageAdvisor.itemId(stack);
                if (id != null) out.putIfAbsent(id, new Info(name(stack), stack, GearReader.tierOf(stack).name(), lower(item.classes())));
            }
            return out;
        }
    }

    private static final class Utils {
        private static final Method HAVE, ICON;

        static {
            try {
                Class<?> screen = Class.forName("com.ravenutils.crafting.CraftingScreen");
                HAVE = screen.getMethod("materialHave", Minecraft.class, String.class);
                ICON = screen.getDeclaredMethod("materialIcon", Minecraft.class, String.class);
                ICON.setAccessible(true);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        static int have(String material) { return (int) call(HAVE, material); }
        static ItemStack icon(String material) { return (ItemStack) call(ICON, material); }

        private static Object call(Method m, String material) {
            try {
                return m.invoke(null, Minecraft.getInstance(), material);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        /** Its costs are what the item salvages into, but it doesn't know how many. */
        static List<Source> sources() {
            List<Source> out = new ArrayList<>();
            for (CraftingRecipe r : CraftingCatalog.all()) {
                Map<String, Integer> gives = new HashMap<>();
                r.costs().forEach(c -> gives.put(c.name(), 0));
                out.add(new Source(r.key(), r.name(), r.icon() == null ? ItemStack.EMPTY : r.icon(), r.rarity(), gives, lower(r.classes())));
            }
            return out;
        }
    }
}
