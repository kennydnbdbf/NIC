package dev.targethealth.client.hud;

/** The gilded boss bar: scrollwork caps and a crest from a small texture, rails and fill drawn to any width. */
public final class GildedBar {
    /** Where to draw. Sprites are cut from gilded_bossbar.png at (u, 0) and are HEIGHT tall. */
    public interface Canvas {
        void fill(int x0, int y0, int x1, int y1, int argb);
        void sprite(int x, int y, int u, int width);
    }

    public static final int HEIGHT = 19, SHEET_W = 128, SHEET_H = 32;
    public static final int LEFT_U = 0, RIGHT_U = 40, CREST_U = 80, CAP = 34, CREST = 41;
    private static final int INSET = 18; // the fill starts this far in at both ends, so its middle is the bar's middle
    private static final int[] MOLTEN = {0xFF7A4508, 0xFF9C5E0E, 0xFFC07A16, 0xFFDD9A25, 0xFFF3BE45, 0xFFFFE08A, 0xFFB97718};

    private GildedBar() { }

    public static void paint(Canvas c, int x, int y, int width, float progress) {
        int left = x + INSET, right = x + width - INSET, inner = right - left, middle = x + width / 2; // widths are odd
        // Rails: dark edge, gold line, inner shadow.
        c.fill(left, y + 3, right, y + 16, 0xFF1A0F03);
        c.fill(left, y + 4, right, y + 5, 0xFFF0C04A);
        c.fill(left, y + 14, right, y + 15, 0xFFB87A1C);
        for (int d = 36; d < inner / 2 - 20; d += 24) { // glints
            c.fill(middle - d - 3, y + 4, middle - d + 4, y + 5, 0xFFFFEDB0);
            c.fill(middle + d - 3, y + 4, middle + d + 4, y + 5, 0xFFFFEDB0);
        }
        c.fill(left, y + 6, right, y + 13, 0xFF2B1A07);

        int filled = Math.round(inner * Math.clamp(progress, 0f, 1f));
        if (progress > 0 && filled == 0) filled = 1;
        for (int row = 0; row < MOLTEN.length; row++) c.fill(left, y + 6 + row, left + filled, y + 7 + row, MOLTEN[row]);
        if (filled > 2 && filled < inner) c.fill(left + filled - 1, y + 6, left + filled, y + 13, 0xFFFFF6D2);

        for (int i = 1; i < 10; i++) { // every tenth, the half taller
            int tick = middle + (i < 5 ? -1 : 1) * Math.round(inner * Math.abs(i - 5) / 10f);
            c.fill(tick, y + (i == 5 ? 7 : 10), tick + 1, y + 13, tick < left + filled ? 0xFF5A3206 : 0xFFC9962F);
        }
        c.sprite(middle - CREST / 2, y, CREST_U, CREST);
        c.sprite(x, y, LEFT_U, CAP);
        c.sprite(x + width - CAP, y, RIGHT_U, CAP);
    }

    /** The server's pack picks one of eight bar widths to fit between the minimap and the screen edge. */
    public static int serverWidth(int guiWidth) {
        return 171 + 84 * Math.clamp((int) ((guiWidth - 338 - 171) / 84f), 0, 7);
    }
}
