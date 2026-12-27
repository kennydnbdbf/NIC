package dev.targethealth.client.esp;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.targethealth.client.Extras;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import org.slf4j.LoggerFactory;

/** Outlines Ravengard mobs through walls, the same way NIC outlines chests and players. */
public final class MobEsp implements ClientModInitializer {
    static final int MOB = 0xFFFF8A3D, BOSS = 0xFFC85CFF;
    private static final Set<String> BOSSES = Set.of("oculus", "oculus_elite", "guardian", "cursed_knight", "iron_core",
            "killer_plant", "goblin_chief", "goblin_larry", "goblin_boss", "wraith_boss", "skeletree", "warden", "hobgoblin");
    private static final Set<String> MOBS = Set.of("skeleton_warrior", "skeleton_knight", "skeleton_archer",
            "moss_skeleton_warrior", "moss_skeleton_knight", "small_bones", "zombie_knight", "wraith", "priest_skeleton",
            "goblin_stabby", "goblin_slinger", "goblin_demon", "goblin_scythe", "demon_grunt", "demon_archer", "demon_imp",
            "demon_bat", "demon_skull", "demon_outcast", "bandit_axe", "bandit_shield", "bandit_mage", "dire_wolf",
            "killer_plant_sprout", "fire_spirit", "jailer", "book_keeper", "book_keeper_minion",
            "normal_mimic", "silver_mimic", "mini_mimic");

    private static volatile boolean enabled = true;
    private static volatile int range = 128;

    @Override
    public void onInitializeClient() {
        load();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
                ClientCommands.literal("mobesp")
                        .executes(c -> {
                            toggle();
                            return changed(c.getSource(), "Mob ESP " + (enabled ? "on" : "off"));
                        })
                        .then(ClientCommands.literal("range").then(ClientCommands.argument("blocks", IntegerArgumentType.integer(8, 128))
                                .executes(c -> {
                                    setRange(IntegerArgumentType.getInteger(c, "blocks"));
                                    return changed(c.getSource(), "Mob ESP range: " + range + " blocks");
                                })))));
    }

public static boolean enabled() { return enabled; }

public static int range() { return range; }

public static void toggle() {
    enabled = !enabled;
    save();
}

public static void setRange(int blocks) {
    blocks = Math.clamp(blocks, 8, 128);
    if (blocks == range) return;
    range = blocks;
    save();
}

/** Outline colour for this entity, or 0 to leave it alone. */
    public static int color(Entity e) {
        String path = enabled && !Extras.off(Extras.killEsp) ? modelOf(e) : null;
        int color = path == null ? 0 : colorOf(path);
        if (color == 0) return 0;
        var self = Minecraft.getInstance().player;
        return self != null && self.distanceToSqr(e) <= (double) range * range ? color : 0;
    }

private static String modelOf(Entity e) {
    if (!(e instanceof Display.ItemDisplay display)) return null;
    var state = display.itemRenderState();
    Identifier model = state == null ? null : state.itemStack().get(DataComponents.ITEM_MODEL);
    return model == null || !model.getNamespace().equals("hypixel_ravengard") ? null : model.getPath();
}

/** Which mob this display is a part of, or null. */
public static String mobOf(Entity e) {
    String path = modelOf(e);
    return path == null || colorOf(path) == 0 ? null : path.split("/", 3)[1];
}

/** Mob body parts are models named entity/(mob)/(part); townsfolk and projectiles are not listed. */
    static int colorOf(String path) {
        if (!path.startsWith("entity/")) return 0;
        int end = path.indexOf('/', 7);
        String mob = end < 0 ? path.substring(7) : path.substring(7, end);
        if (BOSSES.contains(mob)) return BOSS;
        if (mob.endsWith("_elite")) mob = mob.substring(0, mob.length() - 6);
        return MOBS.contains(mob) || mob.startsWith("bottle_mimic") ? MOB : 0;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("targethealth-mobesp.properties");
    }

    private static void load() {
        if (!Files.exists(file())) return;
        try (Reader in = Files.newBufferedReader(file())) {
            Properties p = new Properties();
            p.load(in);
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
            range = Math.clamp(Integer.parseInt(p.getProperty("range", "128")), 8, 128);
        } catch (IOException | IllegalArgumentException e) {
            LoggerFactory.getLogger("targethealth").warn("Could not read mob ESP settings, using defaults", e);
        }
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", String.valueOf(enabled));
        p.setProperty("range", String.valueOf(range));
        try (Writer out = Files.newBufferedWriter(file())) {
            p.store(out, null);
        } catch (IOException e) {
            LoggerFactory.getLogger("targethealth").error("Could not save mob ESP settings", e);
    }
}

private static int changed(FabricClientCommandSource source, String text) {
    source.sendFeedback(Component.literal(text));
        return 1;
    }
}
