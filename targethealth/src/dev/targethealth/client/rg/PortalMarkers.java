// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Finds the portal circles on Ravengard's two maps.
 *
 * Every map icon is a special text character. Its color isn't a real color: it holds the icon's position and
 * rotation. The full map is in the tab screen's header, and the minimap is in the sidebar scoreboard.
 * Both list the portals in the order they spawned.
 */
public final class PortalMarkers {
    private static final FontDescription FONT =
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("hypixel_ravengard", "ravengard"));
    /** Called portal_blue and portal_red in Ravengard's resource pack. Only blue has been seen in a game so far. */
    private static final String BLUE_PORTAL = "\uE104";
    private static final String RED_PORTAL = "\uE105";

    /** The color as sent. It stays the same on the full map for as long as the portal is there. */
    public record Marker(int color) {
        /** 9 bits, in half steps from -128. On the full map one step is 2 blocks, and 0 is the world's center. */
        public float x() {
            return (color >> 15 & 0x1FF) / 2.0F - 128;
        }

        /** The next 9 bits. The last 6 are the rotation, which isn't needed. */
        public float y() {
            return (color >> 6 & 0x1FF) / 2.0F - 128;
        }

        /** World coordinates of the circle's center. Only right for markers on the full map. */
        public double worldX() {
            return x() * 2;
        }

        public double worldZ() {
            return y() * 2;
        }
    }

    private PortalMarkers() {
    }

    public static List<Marker> onFullMap() {
        return find(TabScreen.header);
    }

    /** The lines of the sidebar scoreboard, which Ravengard spreads around the minimap. */
    public static List<Component> sidebarLines(Minecraft client) {
        List<Component> lines = new ArrayList<>();
        if (client.level == null) {
            return lines;
        }
        Scoreboard scoreboard = client.level.getScoreboard();
        Objective sidebar = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (sidebar == null) {
            return lines;
        }
        for (PlayerScoreEntry entry : scoreboard.listPlayerScores(sidebar)) {
            PlayerTeam team = scoreboard.getPlayersTeam(entry.owner());
            lines.add(PlayerTeam.formatNameForTeam(team, entry.ownerName()));
        }
        return lines;
    }

    /** Whether this is Ravengard's map, and not an ordinary tab header. */
    public static boolean isMap(Component header) {
        return header != null && header.visit((Style style, String part) ->
                style.getFont().equals(FONT) ? Optional.of(true) : Optional.empty(), Style.EMPTY).isPresent();
    }

    public static List<Marker> find(Component text) {
        return find(text, BLUE_PORTAL + RED_PORTAL);
    }

    /** All markers that use one of these icons. */
    public static List<Marker> find(Component text, String icons) {
        List<Marker> markers = new ArrayList<>();
        if (text == null) {
            return markers;
        }
        text.visit((Style style, String part) -> {
            if (part.length() == 1 && icons.contains(part) && style.getColor() != null && style.getFont().equals(FONT)) {
                markers.add(new Marker(style.getColor().getValue()));
            }
            return Optional.empty();
        }, Style.EMPTY);
        return markers;
    }
}
