// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import com.mojang.blaze3d.platform.InputConstants;
import dev.targethealth.client.Extras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Opened with the map key. Click a room for a route to it, and right-click one to keep routes out of it.
 *
 * It always shows the custom map, also if that is turned off for the minimap.
 */
public final class MapScreen extends Screen {
    /** From the lower edge of the map to the top of the text. */
    private static final int ABOVE_EDGE = 16;
    private static final int WHITE = 0xFFFFFFFF;
    private static final Component HINT = Component.literal("Click: route   Right-click: avoid room");
    /** The key press that closes the map must not open it again in the next tick. */
    private static final long REOPEN_MILLIS = 250;

    private static long closedAt;

    private MapScreen() {
        super(Component.literal("Map"));
    }

    public static void open(Minecraft client) {
        if (System.currentTimeMillis() - closedAt < REOPEN_MILLIS) {
            return;
        }
        if (CustomMap.isLoaded()) {
            client.setScreenAndShow(new MapScreen());
        } else if (client.player != null) {
            client.player.sendOverlayMessage(snowrain.ui.RavenWidget.MAP_NOTE.mark(Component.literal("No map here")));
        }
    }

    /** Closes once the game is over. */
    @Override
    public void tick() {
        if (!CustomMap.isLoaded()) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Nothing, so the map isn't blurred or darkened. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (!CustomMap.isLoaded()) {
            return;
        }
        CustomMap.drawFull(graphics, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false), true);
        graphics.nextStratum();
        Component text = RoutePlanner.isPossible() ? HINT : Component.literal(RoutePlanner.hasBlocked() ? "No path found" : "Invalid path");
        int bottom = height / 2 + Math.round(MapView.WORLD_RADIUS * MapView.scale());
        HudStyle.outlined(graphics, font, text, (width - font.width(text)) / 2, bottom - ABOVE_EDGE, WHITE);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float scale = MapView.scale();
        click(minecraft, (event.x() - width / 2) / scale, (event.y() - height / 2) / scale, event.button());
        return true;
    }

    /** The place is in blocks. The button is one of Minecraft's MOUSE_BUTTON numbers. */
    static void click(Minecraft client, double x, double z, int button) {
        MapPicture map = MapPicture.current();
        if (map == null || Math.abs(x) > MapView.WORLD_RADIUS || Math.abs(z) > MapView.WORLD_RADIUS) {
            return;
        }
        int room = map.wholeRoomAt(x, z);
        if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            RoutePlanner.block(client, map, room);
        } else if (button == InputConstants.MOUSE_BUTTON_LEFT && !CustomMap.hideDeath(x, z)) {
            RoutePlanner.select(client, map, room);
        }
    }

    /** The map key also closes the map. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (Extras.mapKey != 0 && event.key() == Extras.mapKey) {
            closedAt = System.currentTimeMillis();
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
