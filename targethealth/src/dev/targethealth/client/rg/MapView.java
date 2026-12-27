// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * Where world positions are on Ravengard's two maps. On the full map, the middle of the world is the middle of the
 * screen. On the minimap one block is one pixel, and you are in the middle.
 */
public final class MapView {
    /** From Ravengard's resource pack: one block is one pixel on a screen that is this high. */
    private static final float SCREEN_PIXELS = 540;
    /** The map goes this far from the middle of the world. */
    public static final int WORLD_RADIUS = 256;

    private MapView() {
    }

    /** Whether a map is there to open. Not in lobbies. */
    public static boolean isAvailable() {
        return PortalMarkers.isMap(TabScreen.header);
    }

    /** Whether the full map covers the screen, opened with Minecraft's player list key or the mod's map key. */
    public static boolean isOpen() {
        Minecraft client = Minecraft.getInstance();
        return client.options.keyPlayerList.isDown() || client.gui.screen() instanceof MapScreen;
    }

    /**
     * The place that is in the middle of the minimap right now, as x and z. The server moves the minimap a few times a
     * second, so it is always a bit behind you. Things drawn on it have to use this place too, or they slide around.
     */
    public static double[] minimapMiddle(Minecraft client) {
        for (Component line : PortalMarkers.sidebarLines(client)) {
            for (PortalMarkers.Marker piece : PortalMarkers.find(line, MapPicture.FIRST_PIECES)) {
                // 12 bits each, in quarter blocks from -512
                return new double[]{(piece.color() >> 12) / 4.0 - 512, (piece.color() & 0xFFF) / 4.0 - 512};
            }
        }
        Vec3 viewer = MapView.viewer(client);
        return new double[]{viewer.x, viewer.z};
    }

    /** GUI pixels for each block on the full map. It always fills the same share of the window. */
    public static float scale() {
        Window window = Minecraft.getInstance().getWindow();
        return Math.min(window.getWidth(), window.getHeight()) / SCREEN_PIXELS / window.getGuiScale();
    }

    /** Whether you are dead or watching someone else. */
    public static boolean isSpectating(Minecraft client) {
        LocalPlayer player = client.player;
        return player != null && (player.isSpectator() || player.isDeadOrDying() || client.getCameraEntity() != player
                // Some servers let dead players fly around instead
                || player.getAbilities().mayfly && !player.isCreative());
    }

    /** Where you look from: your own feet, or those of the player you are watching. */
    public static Vec3 viewer(Minecraft client) {
        return client.getCameraEntity() == null ? client.player.position() : client.getCameraEntity().position();
    }

    /** The eyes you look through. While you watch someone, your own body stays where you died. */
    public static Vec3 eyes(Minecraft client) {
        return client.getCameraEntity() == null ? client.player.getEyePosition() : client.getCameraEntity().getEyePosition();
    }
}
