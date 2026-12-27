package dev.targethealth.client.combat;

import dev.targethealth.client.Extras;
import dev.targethealth.client.arena.ArenaAlerts;
import dev.targethealth.client.esp.MobEsp;
import dev.targethealth.client.rg.TeammatePanel;
import dev.targethealth.client.rg.WorldMarker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import snowrain.ui.NicExtras;

/** While you draw a bow: where the arrow flies and lands, and whether it should hit who is there by then. Only shows, never aims. */
public final class BowAim implements ClientModInitializer, HudElement {
    private static final Logger LOGGER = LoggerFactory.getLogger("targethealth");

    // Vanilla arrows: each tick they move, then slow down, then fall.
    static final double SPEED = 3, DRAG = 0.99f, GRAVITY = 0.05;
    // shortcut: air only, an arrow in water slows down far more, add it if a map has fights in water
    private static final int STEPS = 120;
    private static final double SPREAD = 0.007; // blocks off per block flown, typical for a bow's inaccuracy of 1
    private static final double GRACE = 0.3; // how much the server grows a hitbox for an arrow
    private static final double CLOSE = 4; // blocks past someone that still get a MISS
    private static final int SURE = 15, SURE_STILL = 30; // ticks of flight after which a hit is only a maybe
    private static final int HISTORY = 7;
    private static final double RANGE = 128;

    private static final int WHITE = 0xFFFFFFFF, RED = 0xFFFF3030, YELLOW = 0xFFFFD640, BLUE = 0xFF45BAFF, GREY = 0xFFB4B4BC;

    enum Verdict { NONE, HIT, MAYBE, MISS, FRIEND }

    /** velocity is in blocks per tick. floor is the height it falls back to. seen: nothing is in the way of your view. */
    record Target(String name, AABB box, Vec3 velocity, double floor, boolean friend, boolean seen) {
        /** Where it should be in that many ticks: straight on, and back to the floor after a jump. */
        AABB in(double ticks) {
            double up = box.minY > floor || velocity.y > 0 ? velocity.y * ticks - 0.04 * ticks * ticks : 0;
            return box.move(velocity.x * ticks, Math.max(up, Math.min(0, floor - box.minY)), velocity.z * ticks);
        }
    }

    /** end: where the line stops. last: the path point before it. lead: where a missed target will be. */
    record Shot(Verdict verdict, Target target, int last, Vec3 end, Vec3 lead) { }

    /** Positions of the last ticks, oldest first. */
    private static final class Track {
        final List<Vec3> at = new ArrayList<>();
        double floor;
        String name;
        int tick;
    }

    private final Map<Integer, Track> tracks = new HashMap<>();
    private List<Target> targets = List.of();
    private Object level;
    private Vec3 own = Vec3.ZERO, before; // your movement in the last tick, and where you were
    private int ticks;
    private double lead;

    private int released = -1; // when the last shot left the bow, -1 once its arrow is logged
    private double drawn, predicted;
    private String others = "";

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath("targethealth", "bow_aim"), this);
    }

    // ---- the shot ----

    /** 0 to 1 for that many ticks of drawing. */
    static double power(int ticks) { return BowItem.getPowerForTime(ticks); }

    /** Where the arrow is after each tick, the start included. */
    static Vec3[] path(Vec3 start, Vec3 velocity, int steps) {
        Vec3[] path = new Vec3[steps + 1];
        path[0] = start;
        for (int i = 1; i <= steps; i++) {
            path[i] = path[i - 1].add(velocity);
            velocity = velocity.scale(DRAG).add(0, -GRAVITY, 0);
        }
        return path;
    }

    /** Average movement per tick. Nothing for a jump too long to be walking, such as a teleport. */
    static Vec3 velocity(List<Vec3> at) {
        int n = at.size() - 1;
        return n < 1 ? Vec3.ZERO : at.get(n).subtract(at.getFirst()).scale(1.0 / n);
    }

    /**
     * What a path that already ends at the first block hits. lead: how many ticks a target is ahead of what you see
     * once the arrow leaves.
     */
    static Shot judge(Vec3[] path, double lead, List<Target> targets) {
        Shot maybe = null;
        Target near = null;
        Vec3 nearAt = null;
        double nearest = CLOSE;
        for (int i = 1; i < path.length; i++) {
            Vec3 from = path[i - 1], to = path[i];
            Shot hit = null;
            double first = Double.MAX_VALUE;
            for (Target t : targets) {
                AABB box = t.in(lead + i);
                var at = box.contains(from) ? java.util.Optional.of(from) : box.clip(from, to);
                if (at.isPresent()) {
                    double d = from.distanceTo(at.get());
                    if (d >= first) continue;
                    first = d;
                    boolean sure = t.seen && i <= (t.velocity.horizontalDistance() < 0.05 ? SURE_STILL : SURE);
                    hit = new Shot(t.friend ? Verdict.FRIEND : sure ? Verdict.HIT : Verdict.MAYBE, t, i - 1, at.get(), null);
                } else if (!t.friend) {
                    if (maybe == null) {
                        var close = box.inflate(GRACE + SPREAD * path[0].distanceTo(to)).clip(from, to);
                        if (close.isPresent()) maybe = new Shot(Verdict.MAYBE, t, i - 1, close.get(), null);
                    }
                    double d = apart(from, to, box);
                    if (d < nearest) {
                        nearest = d;
                        near = t;
                        nearAt = box.getCenter();
                    }
                }
            }
            if (hit != null) return maybe != null && maybe.target != hit.target ? maybe : hit;
        }
        if (maybe != null) return maybe;
        int last = path.length - 1;
        return new Shot(near == null ? Verdict.NONE : Verdict.MISS, near, Math.max(0, last - 1), path[last], nearAt);
    }

    /** About how far the line from a to b stays from the middle of the box, less the box's own size. */
    private static double apart(Vec3 a, Vec3 b, AABB box) {
        Vec3 way = b.subtract(a), c = box.getCenter();
        double length = way.lengthSqr();
        double t = length == 0 ? 0 : Math.clamp(c.subtract(a).dot(way) / length, 0, 1);
        Vec3 p = a.add(way.scale(t));
        double x = Math.max(0, Math.abs(p.x - c.x) - box.getXsize() / 2), y = Math.max(0, Math.abs(p.y - c.y) - box.getYsize() / 2),
                z = Math.max(0, Math.abs(p.z - c.z) - box.getZsize() / 2);
        return Math.sqrt(x * x + y * y + z * z);
    }

    // ---- who is around ----

    private static boolean drawing(LocalPlayer self) {
        return self.isUsingItem() && self.getUseItem().getItem() instanceof BowItem;
    }

    private static boolean active(Minecraft mc) {
        return Extras.bowAim && !Extras.hidden(Extras.killTracers) && mc.level != null && mc.player != null && NicExtras.inRavengard();
    }

    private void tick(Minecraft mc) {
        ticks++;
        LocalPlayer self = mc.player;
        if (mc.level != level || self == null) {
            level = mc.level;
            before = null;
            released = -1;
            drawn = 0;
        }
        if (!active(mc)) {
            tracks.clear();
            targets = List.of();
            before = null;
            released = -1;
            drawn = 0;
            return;
        }
        Vec3 now = self.position();
        own = before == null || before.distanceTo(now) > 3 ? Vec3.ZERO : now.subtract(before);
        before = now;
        if (self.onGround()) own = new Vec3(own.x, 0, own.z); // the game adds your fall or jump only in the air
        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(self.getUUID());
        // You see them half a ping late, and your release arrives half a ping later.
        lead = info == null ? 0 : Math.clamp(info.getLatency() / 50.0, 0, 6);

        checkArrow(mc, self);
        if (!drawing(self)) {
            tracks.clear();
            targets = List.of();
            return;
        }
        List<Target> found = new ArrayList<>();
        for (Player p : mc.level.players()) {
            if (p == self || !p.isAlive() || p.isSpectator() || p.getUUID().version() != 4 || p.distanceTo(self) > RANGE) continue;
            boolean friend = ArenaAlerts.friend(self, p) || TeammatePanel.isCertain(p);
            Track t = follow(p, p.onGround());
            t.name = p.getScoreboardName();
            found.add(new Target(t.name, p.getBoundingBox(), velocity(t.at), t.floor, friend, !p.isInvisible() && self.hasLineOfSight(p)));
        }
        Vec3 look = self.getViewVector(1);
        for (Entity e : mc.level.entitiesForRendering()) {
            // The invisible box around a mob's model, there is nothing else to measure
            if (!(e instanceof Interaction) || e.distanceTo(self) > RANGE || e.position().subtract(now).dot(look) < 0 || !AutoClicker.enemy(self, e)) continue;
            Track t = follow(e, true);
            if (t.name == null) t.name = mobName(e);
            Vec3 v = velocity(t.at);
            found.add(new Target(t.name, e.getBoundingBox(), new Vec3(v.x, 0, v.z), t.floor, false, true));
        }
        targets = found;
        tracks.values().removeIf(t -> t.tick != ticks);
    }

    private Track follow(Entity e, boolean grounded) {
        Track t = tracks.computeIfAbsent(e.getId(), id -> new Track());
        Vec3 at = e.position();
        if (t.at.isEmpty() || grounded) t.floor = at.y;
        if (!t.at.isEmpty() && t.at.getLast().distanceTo(at) > 1.5) t.at.clear();
        t.at.add(at);
        if (t.at.size() > HISTORY) t.at.removeFirst();
        t.tick = ticks;
        return t;
    }

    private static String mobName(Entity box) {
        List<Entity> parts = new ArrayList<>(box.level().getEntities(box, box.getBoundingBox().inflate(0.5), e -> MobEsp.mobOf(e) != null));
        for (Entity e : box.getRootVehicle().getIndirectPassengers()) if (MobEsp.mobOf(e) != null) parts.addFirst(e);
        return parts.isEmpty() ? "mob" : MobEsp.mobOf(parts.getFirst()).replace('_', ' ');
    }

    // ---- check against the real arrow ----

    /** Logs how fast each arrow really is, because only the server knows. */
    private void checkArrow(Minecraft mc, LocalPlayer self) {
        if (drawing(self)) {
            drawn = power(self.getTicksUsingItem());
            predicted = self.getViewVector(1).scale(SPEED * drawn).add(own).length();
        } else if (drawn > 0) {
            released = drawn >= 0.1 ? ticks : -1;
            others = "";
            drawn = 0;
        }
        if (released < 0) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e.tickCount > 2 || e instanceof Player || e.distanceTo(self) > 12) continue;
            if (e instanceof AbstractArrow arrow && (arrow.getOwner() == null || arrow.getOwner() == self)) {
                LOGGER.info("Bow shot: predicted speed {}, real {} after {} ticks, {}", String.format("%.3f", predicted),
                        String.format("%.3f", arrow.getDeltaMovement().length()), arrow.tickCount, type(e));
                released = -1;
                return;
            }
            if (!others.contains(type(e))) others += " " + type(e);
        }
        if (ticks - released < 5 + lead) return;
        LOGGER.info("Bow shot: predicted speed {}, no arrow entity seen, other new entities:{}", String.format("%.3f", predicted), others);
        released = -1;
    }

    private static String type(Entity e) { return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(); }

    // ---- drawing ----

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer self = mc.player;
        if (!active(mc) || mc.level != level || mc.gui.hud.isHidden() || !drawing(self)) return;
        double power = power(self.getTicksUsingItem());
        if (power < 0.1) return; // too weak, the bow does not shoot
        float partialTick = delta.getGameTimeDeltaPartialTick(true);
        Vec3 start = self.getEyePosition(partialTick).subtract(0, 0.1, 0);
        Vec3[] path = blocks(mc, self, path(start, self.getViewVector(partialTick).scale(SPEED * power).add(own), STEPS));
        Shot shot = judge(path, lead, targets);

        int color = switch (shot.verdict) {
            case HIT -> RED;
            case MAYBE -> YELLOW;
            case FRIEND -> BLUE;
            case MISS -> GREY;
            case NONE -> WHITE;
        };
        // From the bow instead of between your eyes, where you would look along the line and see nothing.
        boolean right = (self.getUsedItemHand() == InteractionHand.MAIN_HAND) == (self.getMainArm() == HumanoidArm.RIGHT);
        Vec3 hand = Vec3.directionFromRotation(0, self.getViewYRot(partialTick) + (right ? 90 : -90)).scale(0.35).add(0, -0.25, 0);
        Vec3 from = start.add(hand);
        double flown = 0;
        for (int i = 1; i <= shot.last + 1; i++) {
            Vec3 at = i > shot.last ? shot.end : path[i];
            flown += path[i - 1].distanceTo(at);
            Vec3 to = at.add(hand.scale(Math.max(0, 1 - flown / 12)));
            if (Extras.bowLine) line(g, mc, from, to, flown, color);
            from = to;
        }
        if (!Extras.bowLanding) return;
        String far = Math.round(start.distanceTo(shot.end)) + "m";
        switch (shot.verdict) {
            case HIT, MAYBE -> WorldMarker.draw(g, shot.end, "✖", color, shot.verdict + " " + shot.target.name, far);
            case FRIEND -> WorldMarker.draw(g, shot.end, "✖", color, shot.target.name, far);
            case MISS -> {
                WorldMarker.draw(g, shot.end, "✖", color, "MISS", far);
                WorldMarker.draw(g, shot.lead, "◇", color, shot.target.name);
            }
            case NONE -> WorldMarker.draw(g, shot.end, "✖", color, far);
        }
    }

    /** Cuts the path at the first block, so nobody behind a wall counts. */
    private static Vec3[] blocks(Minecraft mc, LocalPlayer self, Vec3[] path) {
        for (int i = 1; i < path.length; i++) {
            var hit = mc.level.clip(new ClipContext(path[i - 1], path[i], ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self));
            if (hit.getType() != HitResult.Type.MISS) return cut(path, i, hit.getLocation());
        }
        return path;
    }

    static Vec3[] cut(Vec3[] path, int step, Vec3 at) {
        Vec3[] shorter = java.util.Arrays.copyOf(path, step + 1);
        shorter[step] = at;
        return shorter;
    }

    /** One piece of the path, thinner and fainter the further the arrow has flown. */
    private static void line(GuiGraphicsExtractor g, Minecraft mc, Vec3 a, Vec3 b, double flown, int argb) {
        Camera camera = mc.gameRenderer.mainCamera();
        double da = ahead(camera, a), db = ahead(camera, b), min = 0.5;
        if (da < min && db < min) return;
        // Points behind the camera project mirrored, so the piece starts just in front of it.
        if (da < min) a = a.lerp(b, (min - da) / (db - da));
        else if (db < min) b = b.lerp(a, (min - db) / (da - db));
        Vec3 pa = mc.gameRenderer.projectPointToScreen(a), pb = mc.gameRenderer.projectPointToScreen(b);
        double w = g.guiWidth(), h = g.guiHeight();
        double x = (pa.x + 1) / 2 * w, y = (1 - pa.y) / 2 * h, dx = (pb.x - pa.x) / 2 * w, dy = (pa.y - pb.y) / 2 * h;
        if (!Double.isFinite(x + y + dx + dy)) return;
        double fade = Math.min(1, flown / 60);
        int thick = (int) Math.round(7 - 4 * fade), alpha = (int) (0xE0 - 0x70 * fade);
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().rotate((float) Math.atan2(dy, dx));
        g.pose().scale(0.25f, 0.25f); // quarter pixels, as in Tracers
        g.fill(0, -thick / 2, (int) Math.ceil(Math.hypot(dx, dy) * 4), thick - thick / 2, argb & 0xFFFFFF | alpha << 24);
        g.pose().popMatrix();
    }

    private static double ahead(Camera camera, Vec3 at) {
        Vec3 to = at.subtract(camera.position());
        var f = camera.forwardVector();
        return to.x * f.x() + to.y * f.y() + to.z * f.z();
    }
}
