package dev.targethealth.client.boss;

import dev.targethealth.client.Extras;
import dev.targethealth.client.rg.CustomMap;
import dev.targethealth.client.rg.MapPicture;
import dev.targethealth.client.rg.MapView;
import dev.targethealth.client.rg.PortalMarkers.Marker;
import dev.targethealth.client.rg.RoutePlanner;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** When the chat says a miniboss killed someone, routes you to that miniboss. A route you clicked yourself always stays. */
public final class KillRoute {
    private static final Pattern DEFEATED = Pattern.compile("(\\w{1,16}) was (?:defeated|killed|slain) by (.+?)!?");
    /** The X of a death can reach the map a moment before or after the message. */
    private static final int WAIT = 40;

    record Kill(String victim, String boss) { }

    private static final Map<Marker, Integer> SEEN = new HashMap<>();
    private static Kill pending;
    private static int pendingSince, ticks;

    private KillRoute() { }

    static Kill parse(String text) {
        Matcher m = DEFEATED.matcher(text.replaceAll("§.", "").strip());
        String boss = m.matches() ? Bosses.ofKiller(m.group(2)) : null;
        return boss == null ? null : new Kill(m.group(1), boss);
    }

    public static void onMessage(String text) {
        Minecraft mc = Minecraft.getInstance();
        Kill kill = parse(text);
        if (kill == null || !Extras.killRoute || mc.player == null || kill.victim.equals(mc.player.getGameProfile().name())) return;
        pending = kill;
        pendingSince = ticks;
    }

    public static void onJoin() {
        SEEN.clear();
        pending = null;
    }

    public static void tick(Minecraft mc) {
        ticks++;
        MapPicture map = MapPicture.current();
        if (map == null || !MapView.isAvailable() || mc.player == null) {
            if (pending != null && ticks - pendingSince > WAIT) pending = null;
            return;
        }
        List<Marker> deaths = CustomMap.deaths();
        SEEN.keySet().retainAll(deaths);
        for (Marker d : deaths) SEEN.putIfAbsent(d, ticks);
        if (pending == null) return;

        List<BossSpots.Spot> places = BossMarkers.places(pending.boss);
        // Some minibosses can be in several rooms. The new X on the map says which, if there is exactly one.
        // One from before the message may be someone else's, so that only counts if no newer one comes.
        boolean fixed = places.size() == 1, waited = ticks - pendingSince >= WAIT;
        List<Marker> fresh = deaths.stream().filter(d -> SEEN.get(d) >= pendingSince - (waited ? WAIT : 0) && near(places, d.worldX(), d.worldZ())).toList();
        if (!fixed && fresh.size() != 1 && !waited) return;
        Kill kill = pending;
        pending = null;
        if (RoutePlanner.hasTarget() && !RoutePlanner.isAuto() || BossMarkers.busy() || MapView.isSpectating(mc)) return;
        Vec3 me = mc.player.position();
        double x, z;
        if (!fixed && fresh.size() == 1) {
            x = fresh.getFirst().worldX();
            z = fresh.getFirst().worldZ();
        } else {
            BossSpots.Spot s = nearest(places, me.x, me.z);
            if (s == null) return;
            x = s.x;
            z = s.z;
        }
        if (RoutePlanner.routeTo(mc, map, x, z, kill.boss)) {
            mc.player.sendOverlayMessage(snowrain.ui.RavenWidget.ROUTE.mark(Component.literal("Route to " + kill.boss + ", who killed " + kill.victim)));
        }
    }

    /** A fight can move away from its place, but not across the map. */
    static boolean near(List<BossSpots.Spot> places, double x, double z) {
        return places.stream().anyMatch(s -> Math.hypot(s.x - x, s.z - z) <= 60);
    }

    static BossSpots.Spot nearest(List<BossSpots.Spot> places, double x, double z) {
        return places.stream().min(java.util.Comparator.comparingDouble(s -> Math.hypot(s.x - x, s.z - z))).orElse(null);
    }
}
