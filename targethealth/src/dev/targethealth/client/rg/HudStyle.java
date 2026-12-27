// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/** Shared pieces for drawing in Ravengard's style. */
public final class HudStyle {
    private static final FontDescription ICONS =
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("hypixel_ravengard", "ravengard"));

    private HudStyle() {
    }

    /** One of the pictures in Ravengard's resource pack, which it uses as text characters. */
    public static MutableComponent icon(String character) {
        return Component.literal(character).withStyle(style -> style.withFont(ICONS));
    }

    /** The frame around item descriptions, which Ravengard's resource pack restyles. The size is that of the content. */
    public static void frame(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        TooltipRenderUtil.extractTooltipBackground(graphics, x, y, width, height, null);
    }

    /** Text with a black edge on all sides, so it can be read on any color. */
    public static void outlined(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
        int edge = color & 0xFF000000;
        graphics.text(font, text, x - 1, y, edge, false);
        graphics.text(font, text, x + 1, y, edge, false);
        graphics.text(font, text, x, y - 1, edge, false);
        graphics.text(font, text, x, y + 1, edge, false);
        graphics.text(font, text, x, y, color, false);
    }

    public static void rectangle(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        if (width > 0) {
            graphics.fill(x, y, x + width, y + height, color);
        }
    }
}
