package dev.targethealth.client.arena;

import dev.targethealth.client.Extras;
import dev.targethealth.client.rg.TeammatePanel;
import dev.targethealth.client.rg.WorldMarker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Tells you where other players fight near you. Only knows players the server sends to this client. */
public final class FightAlert implements ClientModInitializer {
    private static final Pattern DEFEATED = Pattern.compile("(\\w{1,16}) was defeated by (.+?)!");
    private static final int ORANGE = 0xFFFFA030;
    private static final int RECENT = 200, SHOWN = 200; // ticks
    private static final double RANGE = 64, MELEE = 5, OURS = 7;

    private record Seen(Vec3 at, int tick, boolean friend) { }

    private final Map<String, Seen> seen = new HashMap<>();
    private Object level;
    private Vec3 place; // of the last fight
    private String what = "";
    private int ticks, placed = -10_000, alerted = -10_000;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        // Another mod can hide a line from the chat
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) chat(message.getString()); });
        ClientReceiveMessageEvents.GAME_CANCELED.register((message, overlay) -> { if (!overlay) chat(message.getString()); });
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath("targethealth", "fight_nearby"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!Extras.graphics || !Extras.fightMarker || !active() || mc.player == null || mc.level != level || mc.gui.hud.isHidden() || place == null || ticks - placed > SHOWN) return;
            WorldMarker.draw(g, place.add(0, 2.2, 0), "⚔", ORANGE, what, Math.round(mc.player.position().distanceTo(place)) + "m");
        });
    }

    private static boolean active() {
        return Extras.fightAlert && !Extras.off(Extras.killArena) && snowrain.ui.NicExtras.inRavengard();
    }

    /** {who died, who did it}, or null when it is another message. */
    static String[] defeat(String text) {
        Matcher m = DEFEATED.matcher(text.replaceAll("§.", "").strip());
        return m.matches() ? new String[] {m.group(1), m.group(2)} : null;
    }

    /** Where that is when you look along yaw. South is 0 and west is 90. */
    public static String way(float yaw, double dx, double dz) {
        int quarter = Math.floorMod((int) Math.round((Math.toDegrees(Math.atan2(-dx, dz)) - yaw) / 90), 4);
        return new String[] {"ahead", "to your right", "behind you", "to your left"}[quarter];
    }

    /** One title per fight: again after 15 seconds, or after 3 when it is somewhere else. */
    static boolean again(int ticksSince, double blocksApart) {
        return ticksSince >= 300 || ticksSince >= 60 && blocksApart > 20;
    }

    private void tick(Minecraft mc) {
        ticks++;
        LocalPlayer self = mc.player;
        if (mc.level != level) {
            level = mc.level;
            seen.clear();
            place = null;
            alerted = -10_000;
        }
        if (self == null || mc.level == null || ticks % 2 != 0 || !active()) return;
        List<Player> enemies = new ArrayList<>(), ours = new ArrayList<>(List.of(self));
        for (Player p : mc.level.players()) {
            if (p == self || p.getUUID().version() != 4 || p.isSpectator()) continue;
            boolean friend = ArenaAlerts.friend(self, p) || TeammatePanel.isCertain(p);
            seen.put(p.getScoreboardName(), new Seen(p.position(), ticks, friend));
            if (p.isAlive()) (friend ? ours : enemies).add(p);
        }
        seen.values().removeIf(s -> ticks - s.tick > RECENT);
        for (Player hurt : enemies) {
            // Someone next to you or a teammate is more likely fighting you.
            if (hurt.hurtTime == 0 || ours.stream().anyMatch(p -> p.distanceTo(hurt) < OURS)) continue;
            for (Player other : enemies) {
                if (other == hurt || !other.isSwinging() || other.distanceTo(hurt) > MELEE || !faces(other, hurt)) continue;
                alert(mc, other.getScoreboardName() + " vs " + hurt.getScoreboardName(), hurt.position());
                return;
            }
        }
    }

    private static boolean faces(Player from, Player to) {
        Vec3 way = to.position().subtract(from.position()).multiply(1, 0, 1).normalize();
        return Vec3.directionFromRotation(0, from.getYHeadRot()).dot(way) > 0.7;
    }

    private void chat(String text) {
        Minecraft mc = Minecraft.getInstance();
        String[] names = defeat(text);
        if (names == null || mc.player == null || mc.level != level || !active()) return;
        Seen spot = null;
        for (String name : names) {
            Seen s = seen.get(name);
            if (name.equals(mc.player.getScoreboardName()) || s != null && s.friend
                    || name.equals(TeammatePanel.nameOf(0)) || name.equals(TeammatePanel.nameOf(1))) return;
            if (spot == null) spot = s; // where the loser was, else the winner
        }
        if (spot != null) alert(mc, names[1] + " beat " + names[0], spot.at);
    }

    private void alert(Minecraft mc, String who, Vec3 at) {
        Vec3 me = mc.player.position();
        if (me.distanceTo(at) > RANGE) return;
        boolean loud = place == null || again(ticks - alerted, at.distanceTo(place));
        place = at;
        what = who;
        placed = ticks;
        if (!loud) return;
        alerted = ticks;
        String detail = who + ", " + Math.round(me.distanceTo(at)) + "m " + way(mc.player.getYRot(), at.x - me.x, at.z - me.z);
        if (Extras.graphics && Extras.fightTitle) {
            mc.gui.hud.setTimes(3, 40, 10);
            mc.gui.hud.setSubtitle(Component.literal(detail));
            mc.gui.hud.setTitle(snowrain.ui.RavenWidget.FIGHT.mark(Component.literal("FIGHT NEARBY").withColor(ORANGE & 0xFFFFFF)));
        }
        mc.player.sendSystemMessage(Component.literal("[Fight] " + detail).withColor(ORANGE & 0xFFFFFF));
        mc.player.playSound(SoundEvents.BELL_BLOCK, 0.6f, 1.4f);
    }
}
