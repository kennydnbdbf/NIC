package dev.targethealth.client.gear;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.ravenutils.crafting.CraftingCatalog;
import com.seniors.ravengardplus.client.Ravengard;
import com.seniors.ravengardplus.client.item.BlockedItems;
import com.seniors.ravengardplus.client.salvage.SalvageAdvisor;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;

/** Everything read from RavenUtils and Ravengard Plus. Either may be missing or have changed, which must never crash. */
public final class RavenData {
    /** costs are the materials' lowercase names, which is also what RavenUtils says the item salvages into. No classes means any class. */
    record Recipe(String name, String rarity, Set<String> costs, Set<String> classes) { }

    /** Blueprint names RavenUtils saved last time. Lag can end its page sweep early, and it calls that finished too. */
    static Set<String> expected = Set.of();

    private RavenData() { }

    /** Before RavenUtils reads the crafting menu again, because it overwrites the names while it does. */
    static void init() {
        try (Reader in = Files.newBufferedReader(FabricLoader.getInstance().getConfigDir().resolve("ravenutils.json"))) {
            expected = names(in);
        } catch (IOException | RuntimeException e) { /* no earlier session to compare with */ }
    }

    /** Another profile has other blueprints. RavenUtils empties its list on the same message. */
    static void onMessage(String text) {
        if (text.toLowerCase(Locale.ROOT).contains("switching profile")) expected = Set.of();
    }

    static Set<String> names(Reader config) {
        var saved = JsonParser.parseReader(config).getAsJsonObject().getAsJsonArray("craftingBlueprintNames");
        return saved == null ? Set.of() : saved.asList().stream().map(JsonElement::getAsString).collect(Collectors.toSet());
    }


    static boolean hasUtils() { return FabricLoader.getInstance().isModLoaded("ravenutils"); }

    /** Empty until RavenUtils has read the whole crafting menu, null when it is missing or incompatible. */
    static List<Recipe> recipes() {
        if (hasUtils()) try {
            return Utils.recipes();
        } catch (LinkageError | RuntimeException e) { /* incompatible */ }
        return null;
    }

    /** RavenUtils re-reads the glyphs from the server pack, so its answer goes first. The rest is that pack's badge and icon of each class. */
    static String classOf(char glyph) {
        if (hasUtils()) try {
            String name = Utils.classOf(glyph);
            if (name != null) return name;
        } catch (LinkageError | RuntimeException e) { /* incompatible */ }
        return switch (glyph) {
            case '\uE200', '\uE225' -> "assassin";
            case '\uE210', '\uE226' -> "knight";
            case '\uE221', '\uE227' -> "hunter";
            case '\uE21E', '\uE228' -> "warrior";
            case '\uF23D', '\uE229' -> "sorcerer";
            case '\uF27A', '\uE22A' -> "shaman";
            default -> null;
        };
    }

    /** Ravengard Plus' item lock. Counts as locked when it can't be asked. */
    static boolean blocked(ItemStack stack) {
        if (!FabricLoader.getInstance().isModLoaded("ravengard-plus")) return false;
        try {
            return Plus.blocked(stack);
        } catch (LinkageError | RuntimeException e) {
            return true;
        }
    }

    /** Marked in Ravengard Plus to never be suggested for replacement. Counts as marked when it can't be asked. */
    static boolean ignored(ItemStack stack) {
        if (!FabricLoader.getInstance().isModLoaded("ravengard-plus")) return false;
        try {
            return Plus.ignored(stack);
        } catch (LinkageError | RuntimeException e) {
            return true;
        }
    }

    /** Whether Ravengard Plus saw this item salvage into something the class uses. RavenUtils only knows unlocked blueprints, so it can miss that. */
    static boolean needed(ItemStack stack) {
        if (!FabricLoader.getInstance().isModLoaded("ravengard-plus")) return false;
        try {
            return Advice.needed(stack);
        } catch (LinkageError | RuntimeException e) {
            return false;
        }
    }

    public static String playerClass(Minecraft mc) {
        if (mc == null || mc.player == null) return null;
        String tab = "", team = "";
        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        if (info != null) {
            if (info.getTabListDisplayName() != null) tab = info.getTabListDisplayName().getString();
            team = PlayerTeam.formatNameForTeam(info.getTeam(), Component.literal(info.getProfile().name())).getString();
        }
        return onlyClass(tab + team + mc.player.getDisplayName().getString());
    }

    /** The class whose glyph is in the text, null for none or several. Glyphs only: a name like "hunterboy" says nothing. */
    static String onlyClass(String text) {
        String found = null;
        for (char c : text.toCharArray()) {
            String name = classOf(c);
            if (name == null) continue;
            if (found != null && !found.equals(name)) return null;
            found = name;
        }
        return found;
    }

    // In classes of their own, so the other mods' classes are only looked up inside the try blocks above.
    private static final class Utils {
        // By reflection: its class extends a Fabric API type this mod is not built against.
        private static final Method CLASS_FOR_GLYPH;

        static {
            try {
                CLASS_FOR_GLYPH = Class.forName("com.ravenutils.feature.RavengardTagRegistry").getMethod("classForGlyph", char.class);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        static List<Recipe> recipes() {
            if (CraftingCatalog.isStale()) return List.of();
            List<Recipe> all = CraftingCatalog.all().stream().map(r -> new Recipe(r.name(), r.rarity(),
                    r.costs().stream().map(c -> c.name().toLowerCase(Locale.ROOT)).collect(Collectors.toSet()),
                    Set.copyOf(r.classes()))).toList();
            if (!all.stream().map(Recipe::name).collect(Collectors.toSet()).containsAll(expected)) return List.of();
            // Read before RavenUtils knew the pack's class glyphs, every recipe looks fit for any class.
            return all.stream().allMatch(r -> r.classes().isEmpty()) ? List.of() : all;
        }

        static String classOf(char glyph) {
            try {
                return (String) CLASS_FOR_GLYPH.invoke(null, glyph);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    // Apart from the lock below: when an update changes this, the lock must keep working.
    private static final class Advice {
        // Its public advice() answers in the salvage menu only.
        private static final Method EVALUATE;

        static {
            try {
                EVALUATE = SalvageAdvisor.class.getDeclaredMethod("evaluate", String.class);
                EVALUATE.setAccessible(true);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        static boolean needed(ItemStack stack) {
            String id = SalvageAdvisor.itemId(stack);
            if (id == null) return false;
            try {
                Object status = EVALUATE.invoke(null, id);
                return status == SalvageAdvisor.Status.USEFUL || status == SalvageAdvisor.Status.MIXED;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

    }

    private static final class Plus {
        // Outside Ravengard it calls nothing blocked, also when it only failed to notice being there.
        static boolean blocked(ItemStack stack) { return !Ravengard.inside() || BlockedItems.isBlocked(stack); }
        static boolean ignored(ItemStack stack) { return com.seniors.ravengardplus.client.item.IgnoredItems.isIgnored(stack); }
    }
}
