package dev.targethealth.client.rg;

import com.mojang.blaze3d.platform.InputConstants;
import dev.targethealth.client.Extras;
import dev.targethealth.client.boss.KillRoute;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Connects the game's events to the map, routes, timers and teammate panel. */
public final class RavenMap implements ClientModInitializer {
    private boolean held;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        // Another mod can hide a line from the chat, which must not hide it from the timers
        ClientReceiveMessageEvents.GAME.register(RavenMap::onMessage);
        ClientReceiveMessageEvents.GAME_CANCELED.register(RavenMap::onMessage);
        ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> reset());

        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, id("route"), (g, delta) -> Waypoints.draw(g));
        HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, id("minimap"),
                (g, delta) -> CustomMap.drawMinimap(g, delta.getGameTimeDeltaPartialTick(false)));
        HudElementRegistry.attachElementAfter(id("minimap"), id("zone_timer"), (g, delta) -> TimerPanel.draw(g));
        HudElementRegistry.attachElementAfter(id("zone_timer"), id("teammates"), (g, delta) -> TeammatePanel.draw(g));
        HudElement full = (g, delta) -> {
            CustomMap.drawTab(g, delta.getGameTimeDeltaPartialTick(false));
            PortalLabels.drawFullMap(g);
        };
        HudElementRegistry.attachElementAfter(VanillaHudElements.PLAYER_LIST, id("full_map"), full);
    }

    private static void reset() {
        TabScreen.header = null;
        PortalTracker.clear();
        PortalLabels.clear();
        ZoneTimer.onJoin();
        TeammatePanel.onJoin();
        MapPicture.clear();
        Waypoints.onJoin();
        RoutePlanner.clear();
        CustomMap.onJoin();
        KillRoute.onJoin();
    }

    private void tick(Minecraft mc) {
        PortalLabels.tick(mc, System.currentTimeMillis());
        ZoneTimer.tick(mc);
        TeammatePanel.tick(mc);
        MapPicture.tick(mc);
        Waypoints.tick(mc);
        RoutePlanner.tick(mc);
        CustomMap.tick(mc);
        KillRoute.tick(mc);
        MapPainter.tick();
        boolean down = Extras.mapKey != 0 && mc.isWindowActive() && InputConstants.isKeyDown(Extras.mapKey);
        if (down && !held && mc.player != null && mc.gui.screen() == null) MapScreen.open(mc);
        held = down;
    }

    private static void onMessage(Component message, boolean overlay) {
        if (overlay) return;
        String text = message.getString();
        TeammatePanel.onMessage(text);
        ZoneTimer.onMessage(text);
        KillRoute.onMessage(text);
        if (!MapView.isAvailable()) return;
        long now = System.currentTimeMillis();
        PortalLabels.onMessage(text, now);
        PortalTracker.Type type = PortalTracker.parse(text);
        if (type != null) {
            PortalTracker.add(type, now);
            PortalLabels.onPortal(type, now);
        }
    }

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("targethealth", path); }
}
