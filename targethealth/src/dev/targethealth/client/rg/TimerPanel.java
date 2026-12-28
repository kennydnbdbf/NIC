// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import dev.targethealth.client.rg.PortalTracker.Type;
import dev.targethealth.client.Extras;
import snowrain.ui.RavenWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * One box with the zone timer on top and the portal timer below. It appears when either of them is about to happen.
 * Both rows are always there, and the box always has the same width, so nothing moves around while you play.
 */
public final class TimerPanel {
    private static final Component CLOCK = HudStyle.icon("\uE002");
    private static final Component PORTAL = HudStyle.icon("\uE00E");
    private static final int TEXT = 0xFFFFFFFF;
    private static final int YELLOW = 0xFFFFC83D;
    private static final int RED = 0xFFFF5A46;
    private static final int DARK_RED = 0xFFB03A2E;
    private static final int BLUE = 0xFF3F7FC4;
    private static final int GRAY = 0xFF9A9AA8;
    private static final int SINGLE = 0xFF66D9FF;
    private static final int CLUSTER = 0xFFFF9F43;
    private static final int EMPTY = 0x60000000;

    /** In the top left corner, as far down as Extras.timerY says. */
    private static final int LEFT = 14;
    /** Wide enough for the longest text and time. */
    private static final int WIDTH = 140;
    private static final int ICON_WIDTH = 11;
    private static final int ROW_HEIGHT = 12;
    private static final int ROW_GAP = 4;
    private static final int TEXT_HEIGHT = 8;
    private static final int PORTAL_WIDTH = 16;

    private TimerPanel() {
    }

    /** During the whole game, also before it starts. */
    public static boolean isShown() {
        return Extras.graphics && (Extras.zoneTimer || Extras.portalTimer) && MapView.isAvailable();
    }

    public static void draw(GuiGraphicsExtractor graphics) {
        if (!isShown() || MapView.isOpen()) {
            return;
        }
        boolean zone = Extras.zoneTimer, portal = Extras.portalTimer;
        int height = (zone ? ROW_HEIGHT : 0) + (zone && portal ? ROW_GAP : 0) + (portal ? TEXT_HEIGHT : 0);
        int top = Extras.timerY;
        Font font = Minecraft.getInstance().font;
        PortalWindow.Status portals = PortalWindow.status();
        boolean split = RavenWidget.ZONE.customized() || RavenWidget.PORTAL.customized();
        if (!split) {
            top = Math.clamp(top, 8, Math.max(8, graphics.guiHeight() - height - 8));
            HudStyle.frame(graphics, LEFT, top, WIDTH, height);
        }
        if (zone) {
            RavenWidget.ZONE.begin(graphics, LEFT-8, top-8, WIDTH+16, ROW_HEIGHT+16);
            try {
                if (split) HudStyle.frame(graphics, LEFT, top, WIDTH, ROW_HEIGHT);
                drawZone(graphics, font, portals != null && portals.open(), LEFT, top);
            } finally { graphics.pose().popMatrix(); }
        }
        if (portal) {
            int y = zone ? top + ROW_HEIGHT + ROW_GAP : top;
            RavenWidget.PORTAL.begin(graphics, LEFT-8, y-8, WIDTH+16, TEXT_HEIGHT+16);
            try {
                if (split) HudStyle.frame(graphics, LEFT, y, WIDTH, TEXT_HEIGHT);
                drawPortals(graphics, font, portals, LEFT, y);
            } finally { graphics.pose().popMatrix(); }
        }
    }

    /** The bar is blue while portals can spawn, which is always while the zone stands still. */
    private static void drawZone(GuiGraphicsExtractor graphics, Font font, boolean portalsOpen, int x, int y) {
        ZoneTimer.Status start = ZoneTimer.beforeStart();
        ZoneTimer.Status zone = ZoneTimer.status();
        if (start != null) {
            row(graphics, font, "Game starts in", TEXT, start.secondsLeft(), start.progress(), YELLOW, x, y);
        } else if (zone != null && !zone.moving()) {
            row(graphics, font, "Zone moves in", TEXT, zone.secondsLeft(), zone.progress(), portalsOpen ? BLUE : GRAY, x, y);
        } else if (zone != null) {
            String label = ZoneTimer.isClosing() ? "Zone closes in" : "Zone stops in";
            row(graphics, font, label, RED, zone.secondsLeft(), zone.progress(), DARK_RED, x, y);
        } else {
            String label = ZoneTimer.isWaiting() ? "Waiting for players" : !ZoneTimer.isRunning() ? "Zone time unknown" : "Zone closed";
            row(graphics, font, label, GRAY, ZoneTimer.UNKNOWN, 0, GRAY, x, y);
        }
    }

    /** The 3 portals of the current wave, such as "Wave 2  S  C  ?", or when the next wave comes. A dash is one that never came. */
    private static void drawPortals(GuiGraphicsExtractor graphics, Font font, PortalWindow.Status portals, int x, int y) {
        graphics.text(font, PORTAL, x, y, TEXT, true);
        boolean incomplete = portals != null && portals.over() && portals.seen().size() < PortalWindow.PORTALS;
        if (portals == null || !portals.open() && !incomplete) {
            ZoneTimer.Status zone = ZoneTimer.status();
            String text = portals == null ? "No portals yet" : portals.over() ? "No more portals"
                    // The last wave sometimes has no portals
                    : portals.wave() == PortalWindow.WINDOWS.size() ? "Possible wave " + portals.wave()
                    : "Wave " + portals.wave() + (zone != null && zone.moving() ? " when it stops" : " comes later");
            graphics.text(font, text, x + ICON_WIDTH, y, GRAY, true);
            return;
        }
        int left = x + ICON_WIDTH;
        graphics.text(font, "Wave " + portals.wave(), left, y, portals.over() ? GRAY : TEXT, true);
        left = x + WIDTH - PortalWindow.PORTALS * PORTAL_WIDTH;
        for (int index = 0; index < PortalWindow.PORTALS; index++) {
            Type type = index < portals.seen().size() ? portals.seen().get(index) : null;
            int color = type == null ? GRAY : type == Type.SINGLE ? SINGLE : CLUSTER;
            graphics.text(font, type == null ? portals.over() ? "-" : "?" : type == Type.SINGLE ? "S" : "C", left + index * PORTAL_WIDTH + 6, y, color, true);
        }
    }

    /** The time is on the right, so it stays in place when the text changes. */
    private static void row(GuiGraphicsExtractor graphics, Font font, String label, int labelColor, int secondsLeft,
            float progress, int barColor, int x, int y) {
        graphics.text(font, CLOCK, x, y, TEXT, true);
        graphics.text(font, label, x + ICON_WIDTH, y, labelColor, true);
        if (secondsLeft != ZoneTimer.UNKNOWN) {
            String time = "%d:%02d".formatted(secondsLeft / 60, secondsLeft % 60);
            graphics.text(font, time, x + WIDTH - font.width(time), y, YELLOW, true);
        }
        HudStyle.rectangle(graphics, x, y + 10, WIDTH, 2, EMPTY);
        HudStyle.rectangle(graphics, x, y + 10, Math.round(WIDTH * progress), 2, barColor);
    }
}
