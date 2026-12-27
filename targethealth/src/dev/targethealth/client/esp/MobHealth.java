package dev.targethealth.client.esp;

import dev.targethealth.client.Extras;
import dev.targethealth.client.TargetHealthFeature;
import dev.targethealth.client.hud.PlayerHealthOverlay;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The players' health bar, above mobs. A Ravengard mob is a set of item displays; its health, if the server sends it,
 * is on the living entity those displays are attached to or standing in.
 */
public final class MobHealth implements ClientModInitializer, HudElement {
    private static final Logger LOGGER = LoggerFactory.getLogger("targethealth");
    private static final double RANGE = 64;
    private static final int FAKE_AFTER = 3;

    private static final Pattern HEALTH_TEXT = Pattern.compile("[\u2764\u2665]|\\d+ ?/ ?\\d+");

    private static final class Track { float last, max; boolean hurt; String name; }

    private final Map<Integer, Track> tracks = new HashMap<>();
    private final Set<String> logged = new HashSet<>();
    // Per kind of mob: has its health ever moved, and how many hits left it unchanged.
    private static final Set<String> REAL = new HashSet<>();
    private static final Map<String, Integer> IGNORED_HITS = new HashMap<>();

    private static Set<Integer> hidden = Set.of(); // entities whose own text our bar replaces
    private List<LivingEntity> shown = List.of();
    private Object level;
    private int ticks;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath("targethealth", "mob_health"), this);
    }

    private void tick(Minecraft mc) {
        if (mc.level != level) { level = mc.level; tracks.clear(); shown = List.of(); hidden = Set.of(); }
        LocalPlayer self = mc.player;
        if (!Extras.mobHp || Extras.hidden(Extras.killHp) || self == null || mc.level == null) { shown = List.of(); hidden = Set.of(); return; }
        if (++ticks % 5 != 0) return;

        Map<LivingEntity, String> found = new LinkedHashMap<>();
        Map<LivingEntity, Entity> roots = new HashMap<>();
        Set<Entity> done = new HashSet<>(); // many displays share one root
        List<LivingEntity> living = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            String mob = MobEsp.mobOf(e);
            if (mob == null || self.distanceToSqr(e) > RANGE * RANGE) continue;
            Entity root = e.getRootVehicle();
            if (!done.add(root)) continue;
            if (living == null) living = living(mc);
            LivingEntity body = body(root, living);
            if (logged.add(mob)) LOGGER.info("Mob health: {} root={} body={} hp={}", mob, root.getType(),
                    body == null ? "none" : body.getType(), body == null ? "?" : body.getHealth() + "/" + body.getMaxHealth());
            if (body != null && found.putIfAbsent(body, mob) == null) roots.put(body, root);
        }
        List<LivingEntity> next = new ArrayList<>();
        Set<Integer> hide = new HashSet<>();
        found.forEach((body, mob) -> {
            Track t = tracks.computeIfAbsent(body.getId(), id -> { Track n = new Track(); n.last = body.getHealth(); return n; });
            t.max = Math.max(t.max, Math.max(body.getMaxHealth(), body.getHealth()));
            boolean hurt = body.hurtTime > 0;
            watch(mob, body.getHealth() != t.last, hurt && !t.hurt);
            t.last = body.getHealth();
            t.hurt = hurt;
            t.name = pretty(mob);
            if (fake(mob) || !body.isAlive()) return; // no bar of ours, so leave theirs
            next.add(body);
            Entity root = roots.get(body);
            hide.add(body.getId());
            hide.add(root.getId());
            for (Entity e : root.getIndirectPassengers()) hide.add(e.getId());
            for (Entity e : body.getIndirectPassengers()) hide.add(e.getId());
        });
        // Labels that float over a mob without being attached to it.
        if (!next.isEmpty()) for (Entity e : mc.level.entitiesForRendering()) {
            String text = label(e);
            if (text == null || hide.contains(e.getId())) continue;
            for (LivingEntity body : next) {
                double up = e.getY() - body.getY();
                if (Math.hypot(e.getX() - body.getX(), e.getZ() - body.getZ()) > 1 || up < -0.5 || up > body.getBbHeight() + 2) continue;
                if (!isLabel(text, tracks.get(body.getId()).name)) continue;
                hide.add(e.getId());
                if (logged.add("label " + found.get(body))) LOGGER.info("Mob health: hiding label '{}' over {}", text, found.get(body));
                break;
            }
        }
        hidden = hide;
        shown = next;
    }

/** True if this entity's name or text would double up with our bar. Players are never included. */
public static boolean hidden(Entity e) {
    return hidden.contains(e.getId()) && !(e instanceof Player && e.getUUID().version() == 4);
}

private static String label(Entity e) {
    if (e instanceof Display.TextDisplay text) return text.textRenderState() == null ? null : text.textRenderState().text().getString();
    return e instanceof ArmorStand && e.hasCustomName() ? e.getCustomName().getString() : null;
}

/** Health or the mob's name. Damage numbers and other floating text stay. */
static boolean isLabel(String text, String name) {
    String plain = text.replaceAll("\u00a7.", "").toLowerCase(Locale.ROOT);
    if (HEALTH_TEXT.matcher(plain).find()) return true;
    for (String word : name.toLowerCase(Locale.ROOT).split(" ")) if (word.length() > 3 && !word.equals("elite") && plain.contains(word)) return true;
    return false;
}

/** goblin_stabby_elite becomes "Elite Goblin Stabby". */
static String pretty(String mob) {
    StringBuilder out = new StringBuilder(mob.endsWith("_elite") ? "Elite" : "");
    for (String word : mob.replaceFirst("_elite$", "").split("_"))
        if (!word.isEmpty()) out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
    return out.toString();
}

/** Some servers send a fixed number instead of the real health. Hits that change nothing give that away. */
    static void watch(String mob, boolean healthMoved, boolean newHit) {
        if (healthMoved) { REAL.add(mob); return; }
        if (!newHit || REAL.contains(mob)) return;
        if (IGNORED_HITS.merge(mob, 1, Integer::sum) == FAKE_AFTER)
            LOGGER.info("Mob health: {} does not change when hit, so its bar is hidden", mob);
    }

    static boolean fake(String mob) {
        return !REAL.contains(mob) && IGNORED_HITS.getOrDefault(mob, 0) >= FAKE_AFTER;
    }

    private static List<LivingEntity> living(Minecraft mc) {
        List<LivingEntity> all = new ArrayList<>();
        for (Entity e : mc.level.entitiesForRendering()) if (canCarry(e)) all.add((LivingEntity) e);
        return all;
    }

    private static boolean canCarry(Entity e) {
        return e instanceof LivingEntity && !(e instanceof ArmorStand) && !(e instanceof Player && e.getUUID().version() == 4);
    }

    /** The living entity the model hangs on, else the closest one standing inside it. */
    private static LivingEntity body(Entity root, List<LivingEntity> living) {
        if (canCarry(root)) return (LivingEntity) root;
        for (Entity e : root.getIndirectPassengers()) if (canCarry(e)) return (LivingEntity) e;
        LivingEntity best = null;
        double range = 1;
        for (LivingEntity e : living) {
            double d = Math.hypot(e.getX() - root.getX(), e.getZ() - root.getZ());
            if (d <= range && Math.abs(e.getY() - root.getY()) <= 2.5) { best = e; range = d; }
        }
        return best;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer self = mc.player;
        if (!Extras.mobHp || Extras.hidden(Extras.killHp) || self == null || mc.level != level) return;
        float partialTick = delta.getGameTimeDeltaPartialTick(true);
        for (LivingEntity body : shown) {
            Track t = tracks.get(body.getId());
            if (t == null || body.isRemoved() || !body.isAlive() || !PlayerHealthOverlay.canSee(self, body)) continue;
            PlayerHealthOverlay.draw(g, mc, mc.gameRenderer.mainCamera(), TargetHealthFeature.config(), t.name, body.getHealth(), t.max,
                    body.getPosition(partialTick).add(0, body.getBbHeight() + 0.35, 0));
        }
    }
}
