package dev.targethealth.client.boss;

import dev.targethealth.client.Extras;
import dev.targethealth.client.rg.CustomMap;
import dev.targethealth.client.rg.MapView;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Learns where Ravengard minibosses are as you find them, and marks them on both maps and in the world. */
public final class BossMarkers implements ClientModInitializer, HudElement {
    private static final Logger LOGGER = LoggerFactory.getLogger("targethealth");
    private static final Pattern ARENA = Pattern.compile("You have (entered|returned from) the (.+) miniboss arena!");
    private static final double SIGHT = 64;
    private static final int SEEN = 0xFFFF4B4B, REMEMBERED = 0xFFFFA63D, EDGE = 0xFF000000;

    /** A saved marker as the /nic menu shows it. */
    public record Known(String id, String name, String where) { }

    private static BossSpots spots;
    private static String map; // dungeon we are in, or null
    private static boolean inArena;
    private int ticks, jumpTick = -1000, enteredTick = -1000;
    private Vec3 last, beforeJump;
    private Object level;

    @Override
    public void onInitializeClient() {
        try {
            spots = new BossSpots(FabricLoader.getInstance().getConfigDir().resolve("targethealth-bosses.json"));
        } catch (IOException e) {
            LOGGER.error("Boss markers are off: could not read saved places", e);
            return;
        }
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) chat(message.getString()); });
        HudElementRegistry.attachElementAfter(VanillaHudElements.PLAYER_LIST,
                Identifier.fromNamespaceAndPath("targethealth", "boss_markers"), this);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
                ClientCommands.literal("bossmap")
                        .then(ClientCommands.literal("toggle").executes(c -> {
                            Extras.bossMarkers = !Extras.bossMarkers;
                            Extras.save();
                            return say(c.getSource(), "Boss markers " + (Extras.bossMarkers ? "shown" : "hidden"));
                        }))
                        .then(ClientCommands.literal("list").executes(c -> list(c.getSource())))
                        .then(ClientCommands.literal("remove").executes(c -> remove(c.getSource())))
                        .then(ClientCommands.literal("add").then(ClientCommands.argument("name", StringArgumentType.greedyString())
                                .executes(c -> add(c.getSource(), StringArgumentType.getString(c, "name")))))));
    }

    // ---- learning ----

    private void tick(Minecraft mc) {
        ticks++;
        LocalPlayer self = mc.player;
        if (self == null || mc.level == null) return;
        if (mc.level != level) { level = mc.level; map = null; if (ticks - enteredTick > 40) inArena = false; } // re-read the map after every server change
        Vec3 now = self.position();
        if (last != null && last.distanceToSqr(now) > 16 * 16) { beforeJump = last; jumpTick = ticks; }
        last = now;
        if (ticks % 10 != 0) return;

        String found = readMap(mc.level.getScoreboard());
        if (found != null) {
            String next = found.isEmpty() ? null : found;
            if (next == null) { inArena = false; spots.newMatch(); }
            if (!java.util.Objects.equals(next, map)) LOGGER.info("Boss markers: map={} known={}", next, next == null ? 0 : spots.on(next).size());
            map = next;
        }
        if (map == null || inArena) return;

        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Display.ItemDisplay display) || self.distanceToSqr(e) > SIGHT * SIGHT) continue;
            var slot = display.getSlot(0);
            Identifier model = slot == null ? null : slot.get().get(DataComponents.ITEM_MODEL);
            if (model == null || !model.getNamespace().equals("hypixel_ravengard")) continue;
            String name = BossSpots.nameOf(model.getPath());
            if (name == null) continue;
            boolean portal = model.getPath().startsWith("item/");
            // Mobs only count once you can actually see them; portals are part of the map.
            if (!portal && !self.hasLineOfSight(e, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, e.getY() + 1)) continue;
            learn(name, portal, !portal, e.position());
        }
    }

    private void chat(String text) {
        if (text.contains("Successfully queued for Ravengard")) {
            inArena = false;
            spots.newMatch();
            return;
        }
        Matcher m = ARENA.matcher(text);
        if (!m.matches()) return;
        inArena = m.group(1).equals("entered");
        if (inArena) enteredTick = ticks;
        if (!inArena || map == null || last == null) return;
        // The message can arrive just before or just after the teleport.
        Vec3 door = ticks - jumpTick <= 40 ? beforeJump : last;
        learn(m.group(2), true, true, door);
    }

    private static void learn(String name, boolean portal, boolean named, Vec3 at) {
        if (Math.abs(at.x) > 256 || Math.abs(at.z) > 256) return; // off the map
        if (!spots.record(map, name, portal, named, at.x, at.y, at.z)) return;
        LOGGER.info("Boss markers: saved {} on {} at {}, {}, {}", name, map, Math.round(at.x), Math.round(at.y), Math.round(at.z));
        save();
    }

    private static void save() {
        try {
            spots.save();
        } catch (IOException e) {
            LOGGER.error("Could not save boss places", e);
        }
    }

    /** The minimap is text on the scoreboard, and each dungeon has its own tile characters. */
    private static String readMap(Scoreboard board) {
        String[] found = {null};
        for (DisplaySlot slot : DisplaySlot.values()) {
            Objective o = board.getDisplayObjective(slot);
            if (o == null) continue;
            scan(o.getDisplayName(), found);
            for (PlayerScoreEntry entry : board.listPlayerScores(o)) {
                scan(entry.ownerName(), found);
                scan(entry.display(), found);
            }
        }
        for (PlayerTeam team : board.getPlayerTeams()) {
            scan(team.getPlayerPrefix(), found);
            scan(team.getPlayerSuffix(), found);
        }
        return found[0];
    }

    private static void scan(Component text, String[] found) {
        if (text == null) return;
        text.visit((Style style, String s) -> {
            for (int i = 0; i < s.length(); i++) {
                String m = BossSpots.mapOf(s.charAt(i));
                if (m != null && (found[0] == null || !m.isEmpty())) found[0] = m;
            }
            return Optional.empty();
        }, Style.EMPTY);
    }

    // ---- drawing ----

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer self = mc.player;
        if (hidden() || self == null || mc.level == null) return;
        Vec3 me = self.getPosition(delta.getGameTimeDeltaPartialTick(true));
        List<BossSpots.Spot> near = spots.on(map).stream()
                .sorted(Comparator.comparingDouble(s -> Math.hypot(s.x - me.x, s.z - me.z))).toList();

        if (mc.options.keyPlayerList.isDown()) {
            if (!Extras.bossMap) return;
            float scale = (float) Math.max(0.5, BossSpots.fullMapScale(g.guiWidth(), g.guiHeight()));
            for (BossSpots.Spot s : near) {
                double[] p = BossSpots.onFullMap(s.x, s.z, g.guiWidth(), g.guiHeight());
                icon(g, mc, p[0], p[1], scale * 1.5f, color(s), s.name, scale);
            }
            return;
        }
        if (MapView.isOpen()) return;
        if (Extras.bossMap && !CustomMap.isOn()) for (int i = near.size() - 1; i >= 0; i--) { // nearest last, so it is on top
            BossSpots.Spot s = near.get(i);
            double[] p = BossSpots.onMinimap(s.x, s.z, me.x, me.z, g.guiWidth());
            if (p[2] == 0) icon(g, mc, p[0], p[1], 1, color(s), null, 1);
            else if (i < 3) icon(g, mc, p[0], p[1], 0.7f, color(s), null, 1);
        }
        if (Extras.bossWorld) for (int i = Math.min(3, near.size()) - 1; i >= 0; i--) inWorld(g, mc, me, near.get(i));
    }

/** On the custom map and minimap, which can turn. The nearest three stay at the edge of the minimap. */
public static void drawOn(GuiGraphicsExtractor g, CustomMap.View view, boolean full) {
    Minecraft mc = Minecraft.getInstance();
    if (!Extras.bossMap || hidden() || mc.player == null) return;
    Vec3 me = mc.player.position();
    List<BossSpots.Spot> near = spots.on(map).stream()
            .sorted(Comparator.comparingDouble(s -> Math.hypot(s.x - me.x, s.z - me.z))).toList();
    for (int i = near.size() - 1; i >= 0; i--) {
        BossSpots.Spot s = near.get(i);
        double x = view.screenX(s.x, s.z), y = view.screenY(s.x, s.z);
        if (full) {
            icon(g, mc, x, y, Math.max(0.5f, view.scale()) * 1.5f, color(s), s.name, Math.max(0.5f, view.scale()));
            continue;
        }
        double dx = x - view.left(), dy = y - view.top(), over = Math.max(Math.abs(dx), Math.abs(dy)) / 63;
        if (over <= 1) icon(g, mc, x, y, 1, color(s), null, 1);
        else if (i < 3) icon(g, mc, view.left() + dx / over, view.top() + dy / over, 0.7f, color(s), null, 1);
    }
}

private static boolean hidden() {
    return spots == null || !Extras.bossMarkers || Extras.hidden(Extras.killMarkers) || inArena || map == null;
}

/** Inside an arena, where the map is not about you. */
static boolean busy() { return inArena; }

/** Everywhere this miniboss has been, on the current map. */
static List<BossSpots.Spot> places(String name) {
    return spots == null || map == null ? List.of() : spots.on(map).stream().filter(s -> s.name.equals(name)).toList();
}

private static int color(BossSpots.Spot s) {
        return s.seen ? SEEN : REMEMBERED;
    }

    private static void inWorld(GuiGraphicsExtractor g, Minecraft mc, Vec3 me, BossSpots.Spot s) {
        Vec3 at = new Vec3(s.x, s.y + 3, s.z);
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 to = at.subtract(camera.position());
        var f = camera.forwardVector();
        if (to.x * f.x() + to.y * f.y() + to.z * f.z() <= 0.05) return; // behind the camera
        Vec3 ndc = mc.gameRenderer.projectPointToScreen(at);
        icon(g, mc, (ndc.x + 1) / 2 * g.guiWidth(), (1 - ndc.y) / 2 * g.guiHeight(), 1, color(s),
                s.name + " " + Math.round(me.distanceTo(new Vec3(s.x, s.y, s.z))) + "m", 0.8f);
    }

    /** A diamond with a dark edge, and a label under it if given. */
    private static void icon(GuiGraphicsExtractor g, Minecraft mc, double x, double y, float size, int color, String label, float textSize) {
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().pushMatrix();
        g.pose().scale(size, size);
        g.pose().rotate((float) (Math.PI / 4));
        g.fill(-4, -4, 4, 4, EDGE);
        g.fill(-3, -3, 3, 3, color);
        g.pose().popMatrix();
        if (label != null) {
            g.pose().translate(0, 6 * size + 1);
            g.pose().scale(textSize, textSize);
            g.text(mc.font, label, -mc.font.width(label) / 2, 0, color, true);
        }
        g.pose().popMatrix();
    }

    // ---- /bossmap ----

    private static int say(FabricClientCommandSource source, String text) {
        source.sendFeedback(Component.literal(text));
        return 1;
    }

    private int list(FabricClientCommandSource source) {
        if (spots.all.isEmpty()) return say(source, "No minibosses found yet. They are saved as you come across them.");
        for (BossSpots.Spot s : spots.all) say(source, s.map + ": " + s.name + " at " + Math.round(s.x) + ", " + Math.round(s.y) + ", " + Math.round(s.z));
        return 1;
    }

    private int add(FabricClientCommandSource source, String name) {
        return say(source, addHere(name));
    }

/** Marks the player's position and says what happened. */
public static String addHere(String name) {
    LocalPlayer self = Minecraft.getInstance().player;
    if (self == null || map == null || inArena) return "Stand where you want it, inside a dungeon";
    int before = spots.all.size();
    learn(name, false, true, self.position());
    return spots.all.size() > before ? "Marked " + name + " here" : name + " is already marked near here";
}

public static boolean inDungeon() { return map != null || inArena; }

public static List<Known> known() {
    return spots == null ? List.of() : spots.all.stream().filter(s -> !s.fixed).map(s -> new Known(id(s), s.name,
            s.map + "  " + Math.round(s.x) + ", " + Math.round(s.y) + ", " + Math.round(s.z))).toList();
}

public static void remove(Known k) {
    if (spots.all.removeIf(s -> !s.fixed && id(s).equals(k.id()))) save();
}

private static String id(BossSpots.Spot s) {
    return s.map + s.name + s.x + "," + s.y + "," + s.z + s.portal;
}

private int remove(FabricClientCommandSource source) {
        Vec3 at = source.getPlayer().position();
        BossSpots.Spot s = map == null ? null : spots.nearest(map, at.x, at.z, 24);
        if (s == null) return say(source, "No marker of yours within 24 blocks. Built-in ones stay.");
        spots.all.remove(s);
        save();
        return say(source, "Removed " + s.name + ".");
    }
}
