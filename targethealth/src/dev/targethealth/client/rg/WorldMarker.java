// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
/*
 * Adapted from Ravengard Plus, https://github.com/Senior-S/Ravengard-Plus (WorldMarker.java, DoorTracker.java and
 * MapCenterMarker.java), licensed under the Apache License 2.0. The license is in licenses/Apache-2.0.txt.
 * Changed for Ravenguard: shorter, uses this mod's own drawing code, and hides behind the open map.
 * Changed again for NIC: only the icon with lines of text is left, without the name tags.
 */
package dev.targethealth.client.rg;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

/** Draws an icon and lines of text on the screen, right where a place in the world is. */
public final class WorldMarker {
    private static final int LINE_HEIGHT = 9;
    private static final int DETAIL = 0xFFC8C8D0;
    /** Full size up to the first distance, getting smaller until the second. */
    private static final double FULL_SIZE_DISTANCE = 6;
    private static final double SMALLEST_DISTANCE = 32;
    private static final float SMALLEST = 0.7F;

    private WorldMarker() {
    }

    /** Smaller if the place is far away. Nothing if it isn't in view. */
    public static void draw(GuiGraphicsExtractor graphics, Vec3 position, String icon, int color, String... lines) {
        Minecraft client = Minecraft.getInstance();
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 offset = position.subtract(camera.position());
        Vector3fc forward = camera.forwardVector();
        // Behind you
        if (offset.x * forward.x() + offset.y * forward.y() + offset.z * forward.z() <= 0) {
            return;
        }
        // From -1 to 1 in both directions
        Vec3 screen = client.gameRenderer.projectPointToScreen(position);
        int x = (int) Math.round((screen.x + 1) / 2 * graphics.guiWidth());
        int y = (int) Math.round((1 - screen.y) / 2 * graphics.guiHeight());
        if (x < -50 || x > graphics.guiWidth() + 50 || y < -30 || y > graphics.guiHeight() + 30) {
            return;
        }
        double far = Math.clamp((offset.length() - FULL_SIZE_DISTANCE) / (SMALLEST_DISTANCE - FULL_SIZE_DISTANCE), 0, 1);
        float scale = (float) (1 - far * (1 - SMALLEST));
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        centered(graphics, client.font, icon, -LINE_HEIGHT, color);
        for (int line = 0; line < lines.length; line++) {
            centered(graphics, client.font, lines[line], line * LINE_HEIGHT, line == 0 ? color : DETAIL);
        }
        graphics.pose().popMatrix();
    }

    private static void centered(GuiGraphicsExtractor graphics, Font font, String text, int y, int color) {
        HudStyle.outlined(graphics, font, Component.literal(text), -font.width(text) / 2, y, color);
    }
}
