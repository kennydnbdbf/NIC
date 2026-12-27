// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.Optional;

/**
 * Reads where the zone is and how big it is from the full map.
 *
 * The full map has two zone characters: the wall as it is now, and where it will stop next. The color holds the
 * center. The size is hidden in invisible spaces just before the character, which push it sideways by that amount.
 */
public final class ZoneRecorder {
    public static final String WALL = "\uE10F";
    public static final String NEXT = "\uE10E";

    /** A square, in world blocks. Size is the length of one side. */
    public record Zone(double centerX, double centerZ, int size) {
    }

    private ZoneRecorder() {
    }

    public static Zone find(Component header, String icon, Font font) {
        Component[] before = {Component.empty()};
        return header.visit((Style style, String part) -> {
            int at = part.indexOf(icon);
            if (at >= 0 && style.getColor() != null) {
                // The spaces are either in the same piece of text or the one just before it
                int size = font.width(at > 0 ? Component.literal(part.substring(0, at)).withStyle(style) : before[0]);
                int color = style.getColor().getValue();
                return Optional.of(new Zone((color >> 12) / 2.0 - 1024, (color & 0xFFF) / 2.0 - 1024, size));
            }
            // Another icon in between means there are no spaces for this one
            boolean isIcon = part.codePoints().anyMatch(point -> Character.getType(point) == Character.PRIVATE_USE);
            before[0] = isIcon ? Component.empty() : Component.literal(part).withStyle(style);
            return Optional.<Zone>empty();
        }, Style.EMPTY).orElse(null);
    }
}
