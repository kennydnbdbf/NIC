package snowrain.ui;

import dev.targethealth.client.Extras;
import dev.targethealth.client.arena.ArenaAlerts;
import dev.targethealth.client.esp.MobEsp;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Comparator;
import java.util.List;

/** Live preview pictures for /nic, 480 x 672: ESP, Map, Combat, Loot, Chests, Alerts and Graphics. */
final class SceneA {
    private static final int INK = 0xFF08070B, WHITE = 0xFFFFFFFF, GREY = 0xFFB4BECB, GOLD = 0xFFFFAA00, MOB = 0xFFFF9A3C, BOSS = 0xFFB45CFF;
    private static final int[] RARITY = {0xFFA0A0A0, 0xFF3CC83C, 0xFF3C82F0, 0xFFA83CF0, 0xFFFFAA00};

    private final Hd h;
    private final Hot hot;
    private final int accent = Hd.theme().accent();
    private final boolean on = Extras.graphics;
    private double down; // how far the scene is moved down, for the clickable parts

    private SceneA(Hd h, Hot hot) {
        this.h = h;
        this.hot = hot;
    }

    static void draw(Hd h, int page, Hot hot) {
        SceneA s = new SceneA(h, hot);
        switch (page) {
            case 0 -> { s.shift(56); s.esp(false); s.shift(-56); }
            case 17 -> s.map();
            case 16 -> s.combat();
            case 10 -> s.loot();
            case 9 -> s.chests();
            case 11 -> s.alerts();
            case 20 -> s.graphics();
            default -> { return; }
        }
        if (!s.on) {
            int y = page == 20 ? 520 : 644;
            h.rect(0, y, 480, 28, 0xE6101216);
            h.center("NIC graphics are off", 240, y + 7, 14, true, WHITE);
            hot.add("NIC graphics", 0, y, 480, 28);
        }
    }

    // ---- drawing helpers ----

    private void shift(double y) { h.g.translate(0, y); down += y; }

    private void go(String title, double x, double y, double w, double height) { hot.add(title, x, y + down, w, height); }

    private static int a(int rgb, double opacity) { return rgb & 0xFFFFFF | (int) (opacity * 255) << 24; }

    private static int hex(String s) { return s.length() == 8 ? (int) Long.parseLong(s, 16) : 0xFF000000 | Integer.parseInt(s, 16); }

    /** Rectangles as "x y w h color", one after the other. */
    private void rects(String list) {
        String[] t = list.trim().split("\\s+");
        for (int i = 0; i < t.length; i += 5) h.rect(num(t[i]), num(t[i + 1]), num(t[i + 2]), num(t[i + 3]), hex(t[i + 4]));
    }

    private static double num(String s) { return Double.parseDouble(s); }

    private static Path2D points(boolean close, String list) {
        String[] t = list.trim().split("[ ,]+");
        double[] xy = new double[t.length];
        for (int i = 0; i < t.length; i++) xy[i] = num(t[i]);
        return Hd.path(close, xy);
    }

    private void poly(String list, int color) { h.fill(points(true, list), color); }

    private void wire(String list, double thick, int color) { h.stroke(points(false, list), thick, color); }

    private void dash(Shape s, double thick, int color, float dash, float gap, float phase) {
        h.g.setColor(new Color(color, true));
        h.g.setStroke(new BasicStroke((float) thick, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] {dash, gap}, phase));
        h.g.draw(s);
    }

    /** Draws something at x, y and scaled. Blocks are drawn without smoothing, or their seams would show. */
    private void at(double x, double y, double scale, boolean blocks, Runnable body) {
        AffineTransform before = h.g.getTransform();
        h.g.translate(x, y);
        h.g.scale(scale, scale);
        if (blocks) h.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        body.run();
        h.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        h.g.setTransform(before);
    }

    private void faded(double opacity, Runnable body) {
        var before = h.g.getComposite();
        h.g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) opacity));
        body.run();
        h.g.setComposite(before);
    }

    /** Soft wide edge and a crisp inner one, as wide at every scale. */
    private void glow(Shape s, double x, double y, double scale, int color, double thick) {
        AffineTransform t = AffineTransform.getTranslateInstance(x, y);
        t.scale(scale, scale);
        Shape placed = t.createTransformedShape(s);
        h.stroke(placed, thick * 2.2, a(color, .24));
        h.stroke(placed, thick, color);
    }

    /** Text on a scene, centered. y is the baseline. */
    private void mid(String s, double x, double y, double size, int color) { h.label(s, x, y - size * .97, size, true, color); }

    private void left(String s, double x, double y, double size, int color) { mid(s, x + Hd.width(s, size, true) / 2, y, size, color); }

    private void plain(String s, double x, double y, double size, boolean bold, int color) { h.text(s, x, y - size * .97, size, bold, color); }

    private void end(String s, double x, double y, double size, boolean bold, int color) { h.right(s, x, y - size * .97, size, bold, color); }

    private void middle(String s, double x, double y, double size, boolean bold, int color) { h.center(s, x, y - size * .97, size, bold, color); }

    /** One part of a blocky figure: lit left edge, shaded right side and bottom. */
    private void box(double x, double y, double w, double height, int c) {
        h.rect(x, y, w, height, c);
        h.rect(x, y, w * .16, height, 0x29FFFFFF);
        h.rect(x, y, w, Math.min(height, w * .07), 0x30FFFFFF);
        h.rect(x + w * .75, y, w * .25, height, 0x42000000);
    }

    private void circle(double x, double y, double r, int color) { h.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r), color); }

    private void shade(double x, double y, double w) {
        h.poly(0x6B000000, x - w, y, x - w * .7, y - w * .16, x + w * .7, y - w * .16, x + w, y, x + w * .7, y + w * .16, x - w * .7, y + w * .16);
    }

    private void light(double x, double y, double r, int rgb) {
        h.g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) r, new float[] {0, .45f, 1},
                new Color[] {new Color(a(rgb, .5), true), new Color(a(rgb, .15), true), new Color(a(rgb, 0), true)}));
        h.g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
    }

    /** Darker, or colored, toward the edges of the whole preview. */
    private void edges(int rgb, double opacity) {
        h.g.setPaint(new RadialGradientPaint(240, (float) (336 - down), 410, new float[] {.5f, 1}, new Color[] {new Color(a(rgb, 0), true), new Color(a(rgb, opacity), true)}));
        h.g.fill(new Rectangle2D.Double(0, -down, 480, 672));
    }

    private void torch(double x, double y, double scale) {
        light(x, y, 95 * scale, 0xFF9C38);
        at(x, y, scale, true, () -> rects("-3 3 6 20 6b4524 1 3 2 20 3f2712 -5 1 10 4 2b2320 -5 -9 10 11 ff8a1f -3 -13 6 6 ff8a1f -3 -7 6 9 ffd24a -1 -4 3 6 fff6c8"));
    }

    private static double random(double x, double y, double z) {
        double t = Math.sin(x * 127.1 + y * 311.7 + z * 74.7) * 43758.5;
        return t - Math.floor(t);
    }

    /** Stone room in perspective. Eyes are at height 0, the back wall at depth, lights are x, y, z. */
    private void room(double horizon, double half, double depth, double[]... lights) {
        double floor = -1.62, top = 3.38;
        for (int row = 0; ; row++) {
            double z = Math.max(.5, depth - row), near = Math.max(.5, z - 1);
            if (z <= .5) break;
            for (int j = 0; j < 2 * half + 1; j++) {
                double x0 = Math.max(-half, -half + j - row % 2 * .5), x1 = Math.min(half, -half + j + 1 - row % 2 * .5);
                if (x1 <= x0) continue;
                stone(horizon, lights, 88, 82, 84, random(row, j, 1), x0, floor, z, x1, floor, z, x1, floor, near, x0, floor, near);
                stone(horizon, lights, 56, 50, 56, random(row, j, 2), x0, top, z, x1, top, z, x1, top, near, x0, top, near);
            }
        }
        for (int row = 0; row < 10; row++) {
            double lo = floor + row * .5, hi = lo + .5, move = row % 2 * .5;
            for (int j = 0; j < 2 * half + 1; j++) {
                double x0 = Math.max(-half, -half + j - move), x1 = Math.min(half, -half + j + 1 - move);
                if (x1 > x0) stone(horizon, lights, 104, 99, 108, random(row, j, 3), x0, hi, depth, x1, hi, depth, x1, lo, depth, x0, lo, depth);
            }
            for (int j = 0; j <= depth; j++) {
                double far = Math.min(depth, depth - j + move), near = Math.max(.5, depth - j - 1 + move);
                if (far > near) for (double x : new double[] {-half, half})
                    stone(horizon, lights, 86, 82, 92, random(row, j, x), x, hi, far, x, hi, near, x, lo, near, x, lo, far);
            }
        }
    }

    private void stone(double horizon, double[][] lights, int r, int g, int b, double noise, double... p) {
        double x = (p[0] + p[3] + p[6] + p[9]) / 4, y = (p[1] + p[4] + p[7] + p[10]) / 4, z = (p[2] + p[5] + p[8] + p[11]) / 4, lit = 0;
        for (double[] l : lights) lit += 1.35 / (1 + .5 * ((x - l[0]) * (x - l[0]) + (y - l[1]) * (y - l[1]) + (z - l[2]) * (z - l[2])));
        lit = Math.min(1.25, lit);
        double f = (.24 + .8 * lit) * (.84 + noise * .3);
        int color = 0xFF000000 | (int) Math.min(235, r * f * (1 + .3 * lit)) << 16 | (int) Math.min(235, g * f * (1 + .04 * lit)) << 8 | (int) Math.min(235, b * f * (1 - .24 * lit));
        double[] xy = new double[8];
        for (int i = 0; i < 4; i++) {
            xy[2 * i] = 240 + p[3 * i] * 240 / p[3 * i + 2];
            xy[2 * i + 1] = horizon - p[3 * i + 1] * 240 / p[3 * i + 2];
        }
        Path2D shape = Hd.path(true, xy);
        h.fill(shape, color);
        h.stroke(shape, 1.3, 0xFF0C0A0F);
    }

    // ---- figures, feet at 0,0 and a player 16 wide and 32 tall ----

    private record Look(int skin, int hair, int eye, int top, int plate, int trim, int leg, int boot, int belt) { }
    private static final Look KNIGHT = new Look(0xFFD9A27C, 0xFF4A2C1D, 0xFF2B5FB8, 0xFF4E5870, 0xFFA9B6C9, 0xFFDFE8F4, 0xFF59637A, 0xFF7D899D, 0xFF6B4526);
    private static final Look MOSS = new Look(0xFFC68E68, 0xFF23180F, 0xFF2F7A3B, 0xFF2D4A35, 0xFF4F7A53, 0xFFB9CF8B, 0xFF4C3B2A, 0xFF2D231B, 0xFF2A1C10);
    private static final Look RED = new Look(0xFFE0B08D, 0xFF8D3D1C, 0xFF333333, 0xFF5B2630, 0xFF8F3B45, 0xFFE0B060, 0xFF3A2B33, 0xFF241A20, 0xFF241A20);
    private static final Path2D MAN = Hd.path(true, -4, -32, 4, -32, 4, -24, 8, -24, 8, -12, 4, -12, 4, 0, -4, 0, -4, -12, -8, -12, -8, -24, -4, -24);
    private static final Path2D GOBLIN = Hd.path(true, -4, -20, 4, -20, 4, -18, 7, -18, 7, -16, 4, -16, 4, -13, 5, -13, 5, -6, 3, -6, 3, 0, -3, 0, -3, -6, -5, -6, -5, -13, -4, -13, -4, -16, -7, -16, -7, -18, -4, -18);
    private static final Path2D BRUTE = Hd.path(true, -5, -40, -3, -40, -3, -37, 3, -37, 3, -40, 5, -40, 5, -37, 4, -37, 4, -32, 8.5, -32, 8.5, -15, 5.5, -15, 5.5, 0, 1, 0, 1, -9, -1, -9, -1, 0, -5.5, 0, -5.5, -15, -8.5, -15, -8.5, -32, -4, -32, -4, -37, -5, -37);
    private static final Path2D SWORD = Hd.path(true, -9.6, -27.5, -8.7, -29, -7.8, -27.5, -7.8, -14.5, -6.2, -14.5, -6.2, -12.9, -7.8, -12.9, -7.8, -9.3, -9.6, -9.3, -9.6, -12.9, -11.2, -12.9, -11.2, -14.5, -9.6, -14.5);
    private static final Path2D SHIELD = Hd.path(true, 3.2, -22, 10.2, -22, 10.2, -13, 8.7, -10, 6.7, -8.4, 4.7, -10, 3.2, -13);

    private void man(Look p) {
        box(-4, -12, 4, 12, p.leg); box(0, -12, 4, 12, p.leg); h.rect(-.15, -12, .3, 12, 0x73000000);
        h.rect(-3.2, -10.5, 2.2, 4, a(p.plate, .55)); h.rect(.8, -10.5, 2.2, 4, a(p.plate, .55));
        box(-4, -4, 4, 4, p.boot); box(0, -4, 4, 4, p.boot);
        for (int x : new int[] {-8, 4}) { box(x, -24, 4, 12, p.top); box(x, -14.5, 4, 2.5, p.skin); box(x, -24, 4, 4.5, p.plate); h.rect(x, -20.2, 4, .6, p.trim); }
        box(-4, -24, 8, 12, p.plate); h.rect(-4, -24, 8, 1, p.trim); h.rect(-1.5, -24, 3, 1.6, p.skin); h.rect(-.4, -22, .8, 7, 0x47FFFFFF);
        rects("-3 -20.5 2 .6 40000000 1 -20.5 2 .6 40000000 -3 -18.5 2 .6 40000000 1 -18.5 2 .6 40000000");
        h.rect(-4, -14, 8, 1.6, p.belt); h.rect(-1, -14.2, 2, 2, p.trim);
        box(-4, -32, 8, 8, p.skin); h.rect(-4, -32, 8, 2, p.hair); h.rect(-4, -30, 1, 3, p.hair); h.rect(3, -30, 1, 3, p.hair); h.rect(-2, -30, 2, .8, p.hair);
        rects("-3 -28 2 1 ffffff 1 -28 2 1 ffffff -.6 -27 1.2 1.2 29000000 -1.5 -25.4 3 .6 bf5a2d22");
        h.rect(-2, -28, 1, 1, p.eye); h.rect(1, -28, 1, 1, p.eye);
    }

    private void goblin() {
        box(-3, -6, 3, 6, 0xFF5A4126); box(0, -6, 3, 6, 0xFF5A4126); box(-5, -13, 2, 7, 0xFF6FA043); box(3, -13, 2, 7, 0xFF6FA043);
        box(-3, -13, 6, 7, 0xFF7A5530); h.rect(-3, -8, 6, 1, 0xFF2F1F10); box(-7, -18, 3, 2, 0xFF6FA043); box(4, -18, 3, 2, 0xFF6FA043); box(-4, -20, 8, 7, 0xFF7FB34D);
        rects("-3 -18 2 1.3 ffe14a 1 -18 2 1.3 ffe14a -2.2 -18 .8 1.3 220000 1.4 -18 .8 1.3 220000 -1 -17 2 1.6 5f8f35 -2.5 -14.8 5 .8 26330f -2 -15.2 .7 .9 ffffff 1.3 -15.2 .7 .9 ffffff");
    }

    private void mimic() {
        h.rect(-8, -14, 16, 14, 0xFF3A2210); box(-7, -13, 14, 5, 0xFFA8692F); h.rect(-7, -8, 14, 3.4, 0xFF3D0A12);
        for (int x = -6; x < 6; x += 3) { h.rect(x, -8, 1.6, 1.8, WHITE); h.rect(x + 1.4, -6.2, 1.6, 1.7, WHITE); }
        box(-7, -4.6, 14, 4.6, 0xFF8D5424);
        rects("-4.5 -11.4 2.6 1.8 ffe14a 2 -11.4 2.6 1.8 ffe14a -3.4 -11.4 1 1.8 220000 2.6 -11.4 1 1.8 220000");
    }

    /** Horned miniboss head around 0,0. */
    private void face(int c) {
        rects("-10 -10 20 20 0b0d10"); h.rect(-10, -13, 5, 6, c); h.rect(5, -13, 5, 6, c); h.rect(-8, -8, 16, 16, c);
        rects("-8 4 16 4 47000000 -8 -8 16 2 66ffffff -5 -3 4 4 0b0d10 1 -3 4 4 0b0d10 -4 4 8 2 0b0d10");
    }

    private void diamond(double x, double y, double r, int c) {
        h.poly(INK, x, y - r - 3, x + r + 3, y, x, y + r + 3, x - r - 3, y);
        h.poly(c, x, y - r, x + r, y, x, y + r, x - r, y);
        h.poly(0x40000000, x, y - r, x + r, y, x, y + r);
        h.poly(0x4DFFFFFF, x, y - r, x, y, x - r, y);
    }

    private void crosshair(double x, double y, int c) {
        h.rect(x - 10, y - 2.5, 20, 5, INK); h.rect(x - 2.5, y - 10, 5, 20, INK);
        h.rect(x - 9, y - 1.2, 18, 2.4, c); h.rect(x - 1.2, y - 9, 2.4, 18, c);
    }

    // ---- 24 x 24 items ----

    private void item(String name, int c, double x, double y, double scale) {
        at(x, y, scale, false, () -> {
            switch (name) {
                case "sword" -> { poly("20,2 22,2 22,4 10,16 8,14", 0xFFEDF3F8); poly("22,2 22,4 10,16 9,15", 0xFF93A4B3); poly("4,12 6,10 14,18 12,20", c); poly("7,15 9,17 4,22 2,20", 0xFF8A5A30); poly("8,16 9,17 4,22 3,21", 0xFF56351A); }
                case "bow" -> { wire("6,3 21,18", 1, 0xFFE6E6E6); poly("6,1 14,3 21,10 23,18 20,18 18,11 13,6 6,4", 0xFFA66B36); poly("14,3 21,10 23,18 21.5,18 19,11 13.5,4.5", 0xFF6B4220); poly("14,4 20,10 18,12 12,6", c); wire("4,20 16,8", 1.6, 0xFFD9C39A); poly("18,6 17,11 13,7", 0xFFDCE4EB); }
                case "helmet" -> { poly("4,21 4,9 8,4 16,4 20,9 20,21 15,21 15,13 9,13 9,21", 0xFFCBD5DE); poly("12,4 16,4 20,9 20,21 15,21 15,13 12,13", 0xFF8796A5); h.rect(4, 10, 16, 2, 0xFF5E6C7A); h.rect(10.5, 1, 3, 9, c); }
                case "shield" -> { poly("4,3 20,3 20,13 17,18 12,22 7,18 4,13", 0xFFDFE8F4); poly("6,5 18,5 18,12.5 15.5,17 12,19.5 8.5,17 6,12.5", c); poly("12,5 18,5 18,12.5 15.5,17 12,19.5", 0x40000000); h.rect(11, 6, 2, 12, 0xFFF0CF72); h.rect(7.5, 9, 9, 2, 0xFFF0CF72); }
                case "chest" -> { poly("3,3 9,3 9,6 15,6 15,3 21,3 21,10 18,10 18,21 6,21 6,10 3,10", 0xFF9FB0C8); poly("12,6 15,6 15,3 21,3 21,10 18,10 18,21 12,21", 0xFF5F7291); h.rect(6, 18, 12, 3, c); }
                case "legs" -> { poly("5,3 19,3 19,21 13.5,21 13.5,10 10.5,10 10.5,21 5,21", 0xFF9FB0C8); poly("12,3 19,3 19,21 13.5,21 13.5,10 12,10", 0xFF5F7291); h.rect(5, 5, 14, 2, c); }
                case "boots" -> { poly("3,6 9,6 9,14 11,16 11,20 2,20 2,15 3,14", 0xFF9FB0C8); poly("15,6 21,6 21,14 22,15 22,20 13,20 13,16 15,14", 0xFF7C8DA9); h.rect(3, 6, 6, 2, c); h.rect(15, 6, 6, 2, c); }
                case "ring" -> { Path2D ring = points(true, "7,9 17,9 21,13 21,18 17,22 7,22 3,18 3,13"); ring.append(points(true, "8.5,12 6,14.5 6,16.5 8.5,19 15.5,19 18,16.5 18,14.5 15.5,12"), false); ring.setWindingRule(Path2D.WIND_EVEN_ODD); h.fill(ring, 0xFFE0AF3E); poly("12,1 17,6 12,11 7,6", c); poly("12,1 12,6 7,6", 0x80FFFFFF); poly("12,11 12,6 17,6", 0x4D000000); }
                case "potion" -> { h.rect(9, 1, 6, 3, 0xFF9A6A3A); h.rect(10, 4, 4, 5, 0xFFD8EAF2); poly("10,8 14,8 19,14 19,21 17,23 7,23 5,21 5,14", 0xFFD8EAF2); poly("6.5,14.5 17.5,14.5 17.5,20.5 16.5,21.5 7.5,21.5 6.5,20.5", c); poly("14,14.5 17.5,14.5 17.5,20.5 16.5,21.5 14,21.5", 0x47000000); h.rect(8, 16, 2, 4, 0xA6FFFFFF); }
                case "scroll" -> { rects("5 5 14 14 ebddb6 15 5 4 14 cfbc8a 3 2 18 4 d6bd84 3 18 18 4 b59a60 7 8 8 1.5 7a6842 7 11 8 1.5 7a6842"); h.rect(12, 13.5, 5, 5, c); }
                case "gem" -> { poly("7,4 17,4 22,10 12,22 2,10", c); poly("7,4 12,4 8,10 2,10", 0x8CFFFFFF); poly("16,10 22,10 12,22", 0x59000000); }
                case "bones" -> { poly("17,4 20,7 7,20 4,17", 0xFFBDB59E); poly("4,7 7,4 20,17 17,20", 0xFFF1EBD8); rects("16 2 4 4 d8d0b8 19 5 4 4 a69e88 1 16 4 4 d8d0b8 4 19 4 4 a69e88 4 2 4 4 fffbeb 1 5 4 4 e0d8c2 19 16 4 4 e0d8c2 16 19 4 4 c8c0aa"); }
                default -> { poly("3,8 14,4 21,8 10,12", 0xFFEFE7D8); poly("3,8 10,12 10,21 3,17", 0xFFC9BDA6); poly("10,12 21,8 21,17 10,21", 0xFFA3967E); poly("3,12 10,16 10,18 3,14", c); poly("10,16 21,12 21,14 10,18", c); } // cloth
            }
        });
    }

    // ---- ESP ----

    private static String key(int code) {
        return com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD.getOrCreate(code).getDisplayName().getString();
    }

    private void tracer(String title, double x, double y, int c) {
        h.line(240, 280, x, y, 5, 0x8C08070B); h.line(240, 280, x, y, 2.4, c);
        h.rect(x - 5, y - 5, 10, 10, INK); h.rect(x - 3, y - 3, 6, 6, c);
        go(title, x - 8, y - 8, 16, 16);
    }

    /** The mockup's scene is 560 high, so the ESP page moves it down a bit. */
    private void esp(boolean small) {
        room(280, 3.5, 6, new double[] {-3.3, 1.5, 4}, new double[] {1.1, 2.2, 5.6}, new double[] {2.6, 1.4, 1.7});
        torch(30, 192, 1); torch(284, 190, .8);
        edges(0x050409, .72);
        boolean esp = on && Prefs.enabled, living = esp && Prefs.alive, ally = living && Prefs.allies, dead = esp && Prefs.dead, chest = on && Chests.enabled, floor = on && Prefs.floorLoot;
        boolean mobs = on && MobEsp.enabled(), rare = on && Extras.rareTracker, gear = on && Extras.playerGear, hp = on && Extras.playerHp;
        int foe = Palette.ALIVE.rgb, team = Palette.TEAM.rgb;

        // Seen through the walls
        if (on && Prefs.portals) {
            int c = Palette.PORTAL.rgb;
            at(0, 0, 1, true, () -> {
                for (int i = 0; i < 9; i++) for (int j = 0; j < 4; j++) h.rect(321 + j * 9.5, 236 + i * 10.9, 9.5, 10.9, a(c, .22 + random(i, j, 9) * .55));
                for (int i = 0; i < 5; i++) { box(310, 225 + i * 24, 11, 24, 0xFF2C2440); box(359, 225 + i * 24, 11, 24, 0xFF2C2440); }
                box(321, 225, 38, 11, 0xFF2C2440); box(321, 334, 38, 11, 0xFF2C2440);
            });
            glow(new Rectangle2D.Double(310, 225, 60, 120), 0, 0, 1, c, 3.5);
            mid("Exit portal", 340, 217, 13, c);
            go("Escape portal ESP", 308, 203, 64, 144);
        }
        if (rare && Extras.rareMarker) {
            at(340, 194, 1.5, true, this::mimic);
            diamond(340, 154, 8, GOLD);
            mid("Mini Mimic 21m", 340, 138, 13, GOLD);
            go("Rare creatures", 290, 124, 100, 72);
        }
        if (on && Extras.bossMarkers && Extras.bossWorld) {
            at(238, 66, .9, false, () -> face(BOSS));
            mid("Jailer 52m", 238, 92, 13, 0xFFD6A6FF);
            go("Miniboss markers", 200, 50, 76, 46);
        }
        if (mobs && Extras.bossOutline) {
            at(415, 377, 4.8, false, () -> { h.fill(BRUTE, 0xCC2A1040); h.fill(BRUTE, a(BOSS, .3)); rects("-3 -34.5 2 1.3 ffffff 1 -34.5 2 1.3 ffffff -2 -32 4 .7 99ffffff"); });
            glow(BRUTE, 415, 377, 4.8, BOSS, 4);
            go("Miniboss outlines", 374, 180, 84, 80);
        }
        if (mobs && Extras.mobOutline) {
            faded(.85, () -> at(50, 384, 3.9, true, this::goblin));
            glow(GOBLIN, 50, 384, 3.9, MOB, 4);
            go("Mob outlines", 22, 300, 56, 86);
        }
        // In the room
        if (living && Prefs.invisible) {
            faded(.22, () -> at(278, 361, 2.8, true, () -> man(KNIGHT)));
            AffineTransform t = AffineTransform.getTranslateInstance(278, 361);
            t.scale(2.8, 2.8);
            dash(t.createTransformedShape(MAN), 2.5, foe, 6, 4, 0);
            go("Invisible players", 256, 270, 44, 92);
        }
        shade(414, 393, 40);
        if (ally) glow(MAN, 414, 393, 3.9, team, 6);
        at(414, 393, 3.9, true, () -> man(MOSS));
        mid("Moss_Knight", 414, 258, 13, ally ? team : WHITE);
        go("Teammates", 372, 244, 84, 150);

        shade(294, 443, 42);
        at(58.8, 88.4, .8, false, () -> {
            Path2D edge = points(true, "250,442 338,442 338,354 311,334 247,334 247,398");
            if (chest) { h.fill(edge, a(Palette.CHEST.rgb, .5)); glow(edge, 0, 0, 1, Palette.CHEST.rgb, 8); }
            poly("250,354 247,334 247,398 250,442", 0xFF4A2C12); poly("250,354 338,354 311,334 247,334", 0xFFB57A3D);
            rects("250 354 88 88 5b3717 255 359 78 21 a56a31 255 388 78 49 96602b 255 359 78 2 d99a56 255 388 78 2 c58846 255 404 78 2 6d431c 255 420 78 2 6d431c 250 380 88 8 2c1a0b 316 359 17 78 33000000 286 373 16 24 3b3b44 288 375 12 20 d5dbe6 295 375 5 20 8e97a8 292 384 4 6 24242c");
            if (chest) h.rect(250, 354, 88, 88, a(Palette.CHEST.rgb, .14));
        });
        go("Chest ESP", 254, 354, 78, 90);

        poly("268,516 462,516 448,524 282,524", 0x66000000);
        Path2D body = points(true, "276,514 455,514 455,492 441,470 318,470 314,450 272,450 276,469");
        if (dead) glow(body, 0, 0, 1, Palette.CORPSE.rgb, 7);
        poly("388,492 455,492 441,470 376,470", 0xFF5A5146); poly("321,492 388,492 376,470 313,470", 0xFF6E4452); poly("428,492 455,492 441,470 418,470", 0xFF3C342D);
        rects("388 492 67 22 443c34 428 492 27 22 2a2420 321 492 67 22 553440 321 494 54 14 7d4c5c 321 494 54 3 a06a7a 375 494 13 14 b89b8a 384 492 5 22 241a18");
        poly("276,469 321,469 314,450 272,450", 0xFF4A3024);
        rects("276 469 45 45 b89b8a 276 469 10 45 4a3024 276 469 45 7 4a3024 311 476 10 38 33000000 301 501 9 3 5a3a32");
        h.line(291, 485, 299, 493, 2.5, 0xFF3A2420); h.line(299, 485, 291, 493, 2.5, 0xFF3A2420);
        if (dead) h.fill(body, a(Palette.CORPSE.rgb, .12));
        go("Corpse ESP", 270, 448, 188, 70);

        shade(50, 502, 26);
        int loot = Palette.FLOOR.rgb;
        if (floor) glow(points(true, "9,1 15,1 15,8 19,14 19,21 17,23 7,23 5,21 5,14 9,8"), 28, 458, 1.85, loot, 5);
        item("potion", 0xFFE23B4E, 28, 458, 1.85);
        if (floor) mid("Potion", 50, 526, 13, loot);
        if (floor && Prefs.floorMarker) diamond(50, 436, 10, loot);
        go("Floor loot ESP", 24, 456, 52, 72);
        go("Show marker icon", 36, 422, 28, 28);

        // The opponent
        double x = 162, y = 507, u = 7.8;
        shade(x, y + 1, 72);
        if (living) for (Shape s : new Shape[] {MAN, SWORD, SHIELD}) glow(s, x, y, u, foe, 9);
        at(x, y, u, true, () -> man(KNIGHT));
        at(x, y, u, false, () -> {
            rects("-9.6 -27.5 1.8 13 dbe7f8 -8.6 -27.5 .8 13 8aa2c8 -11.2 -14.5 5 1.6 e8b84a -8.4 -14.5 2.2 1.6 b27a22 -9.6 -12.9 1.8 3.6 6b4526 -9.6 -9.9 1.8 .7 e8b84a");
            poly("-9.6,-27.5 -8.7,-29 -7.8,-27.5", WHITE);
            h.fill(SHIELD, 0xFFDFE8F4); poly("4,-21.2 9.4,-21.2 9.4,-13.2 8.2,-10.5 6.7,-9.3 5.2,-10.5 4,-13.2", 0xFF3F70B8); poly("6.7,-21.2 9.4,-21.2 9.4,-13.2 8.2,-10.5 6.7,-9.3", 0x40000000);
            rects("6.1 -20.4 1.2 9.2 f0cf72 4.6 -17.4 4.2 1.2 f0cf72");
        });
        go(esp ? "Living players" : "Player ESP", 100, 270, 124, 240);
        double l = x - 103;
        boolean items = gear && Extras.gearItems;
        mid("Ashwick", x, items ? 143 : hp ? 200 : 246, 15, living ? foe : WHITE);
        if (items) {
            String[] names = {"sword", "shield", "chest", "legs", "boots"};
            int[] tiers = {3, 2, 2, 2, 1};
            for (int i = 0; i < 5; i++) {
                double sx = l + i * 42;
                int c = RARITY[tiers[i]];
                h.rect(sx, 149, 38, 40, 0xE608070B); h.rect(sx + 1.5, 150.5, 35, 33, 0xFF24232D); h.rect(sx + 1.5, 150.5, 35, 33, a(c, .2)); h.rect(sx + 1.5, 184, 35, 4, c);
                item(names[i], c, sx + 5, 153, 1.17);
            }
            go("Gear row", l, 149, 206, 40);
        }
        if (gear && Extras.gearClass) {
            h.rect(l, 214, 24, 24, INK); h.rect(l + 1.5, 215.5, 21, 21, 0xFF24232D);
            item("shield", 0xFF4D7FC4, l + 3, 217, .75);
            go("Class icon", l, 214, 24, 24);
        }
        if (hp) {
            double bar = l + 28, w = 178;
            int c = gear && Extras.gearColor ? RARITY[2] : 0xFF3CC83C;
            if (Extras.hpText) mid("86 HP", bar + w / 2, 211, 14, WHITE);
            if (Extras.hpBar) {
                h.rect(bar, 218, w, 16, INK); h.rect(bar + 2, 220, w - 4, 12, 0xFF2A2933);
                h.rect(bar + 2, 220, (w - 4) * .86, 12, c); h.rect(bar + 2, 220, (w - 4) * .86, 4, 0x52FFFFFF); h.rect(bar + 2, 229, (w - 4) * .86, 3, 0x40000000);
            }
            go("HP above players", bar, 198, w, 38);
        }

        // Lines from the crosshair
        if (Extras.tracerMobs && mobs) { if (Extras.mobOutline) tracer("Mob tracers", 50, 345, MOB); if (Extras.bossOutline) tracer("Mob tracers", 415, 225, BOSS); }
        if (Extras.tracerPlayers && living) { tracer("Player tracers", x, 360, foe); if (Prefs.invisible) tracer("Player tracers", 278, 310, foe); if (ally) tracer("Player tracers", 414, 340, team); }
        if (Extras.tracerChests && chest) tracer("Chest tracers", 294, 366, Palette.CHEST.rgb);
        if (Extras.tracerRare && rare) tracer("Rare creature tracers", 340, 186, GOLD);
        crosshair(240, 280, WHITE);
        if (small) return;

        // Why something that is on can't be seen
        double line = -20;
        if (Prefs.espKey != 0) { left("ESP key: " + key(Prefs.espKey), 20, line, 13, accent); go("Toggle ESP", 20, line - 14, 180, 18); line += 18; }
        if (!on) return;
        if (Extras.tracerMobs && !mobs) { left("Mob tracers need Mob ESP on", 20, line, 13, WHITE); go("Mob ESP", 20, line - 14, 220, 18); line += 18; }
        if (Extras.tracerPlayers && !living) { left("Player tracers need " + (esp ? "Living players" : "Player ESP") + " on", 20, line, 13, WHITE); go(esp ? "Living players" : "Player ESP", 20, line - 14, 240, 18); line += 18; }
        if (Extras.tracerChests && !chest) { left("Chest tracers need Chest ESP on", 20, line, 13, WHITE); go("Chest ESP", 20, line - 14, 220, 18); line += 18; }
        if (Extras.tracerRare && !rare) { left("Rare creature tracers need Rare creatures on", 20, line, 13, WHITE); go("Rare creatures", 20, line - 14, 300, 18); }
    }

    // ---- Graphics ----

    private void graphics() {
        esp(true);
        if (on) mini(362, 14, 104, .42);
        timers(12, 14);
        // What doesn't fit in this scene
        h.rect(0, 548, 480, 124, 0xFF0D0E12); h.rect(0, 548, 480, 2, on ? accent : 0xFF48515A);
        Object[][] parts = {
            {"Health title", Extras.healthTitle, "Low health title"}, {"Rare title", Extras.rareTitle, "Rare creature title"}, {"Fight title", Extras.fightTitle, "Fight title"}, {"Arena title", Extras.arenaTitle, "Arena title"},
            {"Full blue title", Extras.gearAlertTitle, "Full blue title"}, {"Party title", Extras.partyTitle, "Request title"}, {"Rare loot title", Pickup.show, "Pickup title"}, {"Potion reminder", Extras.potionReminder, "Healing potion reminder"},
            {"Fight marker", Extras.fightMarker, "Fight marker"}, {"Next door", Extras.routeMarkers, "Route markers"}, {"Door markers", Extras.doorMarkers, "Door markers"}, {"Bow landing", Extras.bowLanding, "Landing marker"},
            {"Arrow path", Extras.bowLine, "Arrow path"}, {"Portal counts", Extras.portalLabels, "Portals left"}, {"Death circles", Extras.deathPings, "Death pings"}, {"Waypoints", nic.kuudra.Waypoints.enabled(), "Waypoints"},
            {"Outside risk", Extras.arenaPanel, "Outside risk panel"}, {"Teammates", Extras.teammatePanel, "Teammate panel"}, {"Player list", Roster.cfg.enabled, "Player roster"}, {"Target health", dev.targethealth.client.TargetHealthFeature.config().enabled, "Target health"},
            {"Last hit", LastHit.enabled, "Last hit damage"}, {"Mob health", Extras.mobHp, "HP above mobs"}, {"Gold boss bar", Extras.gildedBoss, "Gilded boss bar"}, {"Health, stamina", Prefs.align, "Align hotbar and bars"},
            {"Status widgets", Prefs.hud, "Status bar"}, {"Salvage screen", Extras.salvageMenu, "NIC salvage menu"}, {"Auto-add", Extras.addButtons, "Auto-add buttons"}};
        for (int i = 0; i < parts.length; i++) {
            double x = 8 + i % 4 * 117, y = 553 + i / 4 * 17;
            boolean lit = on && (Boolean) parts[i][1];
            h.rect(x, y, 113, 15, lit ? 0xFF24262E : 0xFF15161B); h.rect(x, y, 4, 15, lit ? accent : 0xFF3A3D46);
            h.text((String) parts[i][0], x + 10, y + 1, 13, false, lit ? WHITE : 0xFF6C7280);
            go((String) parts[i][2], x, y, 113, 15);
        }
    }

    // ---- Map ----

    private static final int[][] ROOMS = {{40, 44, 64, 52}, {138, 36, 76, 60}, {252, 48, 60, 56}, {36, 140, 56, 70}, {130, 136, 88, 72}, {256, 146, 58, 62}, {44, 252, 70, 56}, {148, 250, 60, 60}, {244, 250, 72, 64}, {36, 350, 60, 66}, {134, 352, 84, 62}, {258, 356, 56, 56}, {60, 458, 76, 56}, {184, 456, 92, 60}};
    private static final int[][] HALLS = {{100, 63, 42, 14}, {210, 63, 46, 14}, {61, 92, 14, 52}, {169, 92, 14, 48}, {88, 168, 46, 14}, {214, 168, 46, 14}, {277, 100, 14, 50}, {61, 206, 14, 50}, {277, 204, 14, 50}, {110, 273, 42, 14}, {204, 273, 44, 14}, {61, 304, 14, 50}, {169, 306, 14, 50}, {277, 310, 14, 50}, {92, 376, 46, 14}, {214, 376, 48, 14}, {73, 412, 14, 50}, {195, 410, 14, 50}, {261, 408, 14, 52}, {132, 479, 56, 14}};
    private static final int PORTAL = 0xFF38FFCD, PING = 0xFFFF4040, ZONE = 0xFFFF5A6B;
    private static final double[][] PORTALS = {{146, 160, 3}, {98, 482, 2}, {302, 176, 1}};
    private static final double YOU_X = 176, YOU_Y = 383, FACING = Math.toRadians(35);

    private void floors() {
        for (int[][] set : new int[][][] {HALLS, ROOMS}) for (int[] r : set) h.rect(r[0] - 4, r[1] - 4, r[2] + 8, r[3] + 10, 0xFF090B0D);
        for (int[][] set : new int[][][] {HALLS, ROOMS}) for (int[] r : set) h.rect(r[0] - 3, r[1] - 3, r[2] + 6, r[3] + 6, 0xFF5A636E);
        for (int[] r : HALLS) h.rect(r[0], r[1], r[2], r[3], 0xFF2B3036);
        for (int[] r : ROOMS) {
            h.rect(r[0], r[1], r[2], r[3], 0xFF30363D);
            for (int x = 0; x < r[2]; x += 16) for (int y = 0; y < r[3]; y += 16) h.rect(r[0] + x, r[1] + y, Math.min(15, r[2] - x), Math.min(15, r[3] - y), 0xFF444C55);
            h.rect(r[0], r[1], r[2], 3, 0x59000000); h.rect(r[0], r[1], 3, r[3], 0x40000000);
            h.rect(r[0] + 4, r[1] + 4, 5, 5, 0xFFFFB03A); h.rect(r[0] + r[2] - 9, r[1] + 4, 5, 5, 0xFFFFB03A);
        }
    }

    private void door(double x, double y, boolean turned, boolean open, double scale) {
        at(x, y, scale, false, () -> {
            if (turned) h.g.rotate(Math.PI / 2);
            rects(open ? "-11 -4 7 8 0b0d10 4 -4 7 8 0b0d10 -10 -3 5 6 4be07a 5 -3 5 6 4be07a" : "-11 -4 22 8 0b0d10 -10 -3 20 6 ff5252 -10 -3 20 2 ff9a9a");
        });
    }

    /** Everything under the labels, on the big map and the minimap. */
    private void mapLayers(double wide, double marks) {
        floors();
        if (!on || !Extras.customMap) return;
        if (Extras.mapZone) {
            Path2D outside = new Path2D.Double(Path2D.WIND_EVEN_ODD);
            outside.append(new Rectangle2D.Double(-300, -300, 1100, 1200), false);
            outside.append(new Ellipse2D.Double(30, 25, 350, 350), false);
            h.fill(outside, 0x2BD0243A);
            h.stroke(new Ellipse2D.Double(30, 25, 350, 350), 5, 0xFF0B0D10); h.stroke(new Ellipse2D.Double(30, 25, 350, 350), 2.5, ZONE);
        }
        if (Extras.mapPortals) for (double[] p : PORTALS) {
            circle(p[0], p[1], 13 * marks, a(PORTAL, .25)); h.stroke(new Ellipse2D.Double(p[0] - 13 * marks, p[1] - 13 * marks, 26 * marks, 26 * marks), 2 * marks, PORTAL);
            h.rect(p[0] - 4, p[1] - 6, 8, 12, PORTAL); h.rect(p[0] - 2, p[1] - 4, 4, 10, 0xFF0C5A49);
        }
        if (Extras.routeLine) {
            String route = "176,383 176,280 284,280 284,76";
            wire(route, wide + 4, 0xFF0B0D10); wire(route, wide, accent); dash(points(false, route), wide / 3, WHITE, 6, 14, 0);
        }
        rects("273 65 22 22 0b0d10"); h.rect(275, 67, 18, 18, accent); rects("280 72 8 8 0b0d10");
        if (Extras.killRoute) {
            Path2D route = points(false, "176,383 68,383 68,84");
            h.stroke(route, wide + 4, 0xFF0B0D10); dash(route, wide, 0xFFFF3B3B, 7, 11, 0); dash(route, wide, 0xFFFFC93C, 7, 11, 9);
        }
        if (Extras.doorMarkers) { door(176, 350, false, true, marks); door(132, 383, true, true, marks); door(220, 383, true, false, marks); door(202, 416, false, false, marks); }
        if (Extras.mapDeaths) for (double[] p : new double[][] {{254, 490}, {50, 190}, {304, 300}, {202, 362}}) {
            h.line(p[0] - 5, p[1] - 5, p[0] + 5, p[1] + 5, 5, 0xFF0B0D10); h.line(p[0] + 5, p[1] - 5, p[0] - 5, p[1] + 5, 5, 0xFF0B0D10);
            h.line(p[0] - 4, p[1] - 4, p[0] + 4, p[1] + 4, 2.5, WHITE); h.line(p[0] + 4, p[1] - 4, p[0] - 4, p[1] + 4, 2.5, WHITE);
        }
        if (Extras.mapTeammates) for (double[] p : new double[][] {{152, 366}, {184, 296}}) { h.rect(p[0] - 5 * marks, p[1] - 5 * marks, 10 * marks, 10 * marks, 0xFF0B0D10); h.rect(p[0] - 3.5 * marks, p[1] - 3.5 * marks, 7 * marks, 7 * marks, Palette.TEAM.rgb); }
    }

    private static final Object[][] BOSSES = {{"Hobgoblin", 68, 66}, {"Priest", 176, 60}, {"Wraith", 194, 160}, {"Jailer", 288, 376}, {"Larry", 236, 478}};

    private void arrow(double x, double y, double turn, double scale) {
        at(x, y, scale, false, () -> {
            h.g.rotate(turn);
            h.poly(0xFF0B0D10, 0, -17, 14, 15, 0, 8, -14, 15);
            h.poly(WHITE, 0, -13, 10, 11, 0, 5, -10, 11); h.poly(0xFFB9C4CF, 0, -13, 10, 11, 0, 5);
        });
    }

    private void mini(double x, double y, double size, double scale) {
        double c = size / 2, turn = on && Extras.customMap && Extras.rotateMinimap ? -FACING : 0;
        h.rect(x - 5, y - 5, size + 10, size + 10, 0xFF0B0D10); h.rect(x - 3, y - 3, size + 6, size + 6, on && Extras.customMap ? accent : 0xFF48515A);
        h.rect(x, y, size, size, 0xFF101318);
        Shape clip = h.g.getClip();
        h.g.clip(new Rectangle2D.Double(x, y, size, size));
        at(x + c, y + c, scale, false, () -> {
            h.g.rotate(turn);
            h.g.translate(-YOU_X, -YOU_Y);
            mapLayers(7, 1.5);
            if (on && Extras.bossMarkers && Extras.bossMap) for (Object[] b : BOSSES) at((Integer) b[1], (Integer) b[2], .65 / scale, false, () -> { h.g.rotate(-turn); face(BOSS); });
        });
        arrow(x + c, y + c, FACING + turn, .75);
        h.g.setClip(clip);
        double nx = x + c + Math.sin(turn) * (c - 11), ny = y + c - Math.cos(turn) * (c - 11);
        h.rect(nx - 9, ny - 9, 18, 18, 0xFF0B0D10); h.frame(nx - 9, ny - 9, 18, 18, 1, on ? accent : 0xFF48515A);
        middle("N", nx, ny + 5, 13, true, on ? accent : WHITE);
        go("Turn minimap with you", x, y, size, size);
    }

    /** The countdown box, or nothing when both timers are off. */
    private void timers(double x, double y) {
        int rows = (Extras.zoneTimer ? 1 : 0) + (Extras.portalTimer ? 1 : 0);
        if (!on || rows == 0) return;
        h.rect(x, y, 126, rows * 23 + 8, 0xF00B0D10); h.frame(x, y, 126, rows * 23 + 8, 1, accent);
        double line = y + 4;
        if (Extras.zoneTimer) { h.rect(x + 1, line + 3, 3, 17, 0xFFFF8A95); plain("Zone moves", x + 9, line + 16, 13, false, WHITE); end("1:24", x + 120, line + 16, 13, true, 0xFFFF8A95); go("Zone timer", x, line, 126, 23); line += 23; }
        if (Extras.portalTimer) { h.rect(x + 1, line + 3, 3, 17, PORTAL); plain("Wave 3 C", x + 9, line + 16, 13, false, WHITE); end("0:48", x + 120, line + 16, 13, true, PORTAL); go("Portal waves", x, line, 126, 23); }
    }

    /** Text on a dark plate, kept between two edges. y is its top. */
    private void tag(String s, double x, double y, int color, int back, double min, double max) {
        double w = Hd.width(s, 13, true) + 10, c = Math.clamp(x, min + w / 2, max - w / 2);
        h.rect(c - w / 2, y, w, 18, back);
        middle(s, c, y + 13.5, 13, true, color);
    }

    private void bricks(double top, double bottom) {
        h.rect(0, top, 480, bottom - top, 0xFF14161B);
        int[] shades = {0xFF24272F, 0xFF292D36, 0xFF20232A};
        for (int r = 0; top + r * 28 < bottom; r++) for (int x = r % 2 * -30; x < 480; x += 60) {
            double y = top + r * 28;
            h.rect(x + 1, y + 1, 58, Math.min(26, bottom - y - 1), shades[(r * 5 + (x + 30) / 30) % 3]); h.rect(x + 1, y + 1, 58, 2, 0x993A3F4A);
        }
    }

    private void map() {
        boolean map = on && Extras.customMap;
        bricks(0, 672);
        h.rect(0, 0, 480, 672, 0x5907090B);
        torch(401, 330, .8);
        h.rect(15, 15, 322, 530, 0xFF0B0D10); h.rect(18, 18, 316, 524, map ? accent : 0xFF48515A); h.rect(20, 20, 312, 520, 0xFF14181D);
        go("Map and routes", 15, 15, 322, 530);
        Shape clip = h.g.getClip();
        h.g.clip(new Rectangle2D.Double(20, 20, 312, 502));
        faded(on && !Extras.customMap ? .25 : 1, () -> {
            mapLayers(4, 1);
            if (map && Extras.deathPings) for (double[] p : new double[][] {{254, 490}, {50, 190}, {304, 300}, {202, 362}}) {
                circle(p[0], p[1], 11, a(PING, .25)); h.stroke(new Ellipse2D.Double(p[0] - 11, p[1] - 11, 22, 22), 2.5, PING); h.stroke(new Ellipse2D.Double(p[0] - 17, p[1] - 17, 34, 34), 1.5, a(PING, .6));
                go("Death pings", p[0] - 17, p[1] - 17, 34, 34);
            }
            if (map && Extras.portalLabels) for (double[] p : PORTALS) { tag((int) p[2] + " left", p[0], p[1] + 15, PORTAL, 0xFF0B0D10, 22, 330); go("Portals left", p[0] - 24, p[1] - 14, 48, 46); }
            if (map && Extras.bossMarkers && Extras.bossMap) for (Object[] b : BOSSES) {
                int x = (Integer) b[1], y = (Integer) b[2];
                at(x, y, 1, false, () -> face(BOSS));
                tag((String) b[0], x, y + 15, 0xFFE4D2FF, 0xFF0B0D10, 22, 330);
                go("Miniboss markers", x - 14, y - 14, 28, 46);
            }
            arrow(YOU_X, YOU_Y, FACING, 1);
        });
        h.g.setClip(clip);
        if (map && Extras.killRoute) go("Route to miniboss kills", 62, 215, 12, 160);
        if (on && !Extras.customMap) tag("Map and routes is off", 176, 270, WHITE, 0xFF0B0D10, 22, 330);
        h.rect(20, 522, 312, 18, 0xFF0B0D10);
        end(Extras.mapKey == 0 ? "No map key set" : key(Extras.mapKey) + " opens the map", 326, 535.5, 13, false, 0xFFC3CCD4);
        go("Map key", 190, 522, 142, 18);
        if (map && Extras.doorMarkers) {
            door(38, 531, false, true, 1); plain("Open", 53, 535.5, 13, false, WHITE); door(104, 531, false, false, 1); plain("Closed", 119, 535.5, 13, false, WHITE);
            go("Door markers", 24, 522, 140, 18);
        }
        mini(355, 390, 92, .4);
        if (on && Extras.teammatePanel) {
            panel(341, 490, 120, 55);
            String[] mates = {"Verdane", "Moss_Knight"};
            for (int i = 0; i < 2; i++) {
                double row = 493 + i * 25;
                h.rect(343, row + 2, 4, 20, i == 0 ? 0xFF2FC4A0 : 0xFFC8923C); plain(mates[i], 352, row + 13, 13, false, WHITE);
                h.rect(352, row + 17, 102, 5, 0xFF3A1519); h.rect(352, row + 17, i == 0 ? 66 : 102, 5, 0xFF3FD162);
            }
            go("Teammate panel", 341, 490, 120, 55);
        }
        double y = Extras.timerY + 8;
        if (on && (Extras.zoneTimer || Extras.portalTimer)) {
            dash(Hd.path(false, 401, 8, 401, y), 1, a(accent, .7), 3, 4, 0);
            timers(344, y);
            int rows = (Extras.zoneTimer ? 1 : 0) + (Extras.portalTimer ? 1 : 0);
            tag(Extras.timerY + " px", 401, y + rows * 23 + 11, 0xFFC3CCD4, 0xFF0B0D10, 341, 461);
            go("Timer height", 341, y + rows * 23 + 8, 120, 22);
        }

        // The same things in the world
        h.rect(15, 553, 450, 86, 0xFF0B0D10); h.rect(17, 555, 446, 82, 0xFF48515A);
        h.g.clip(new Rectangle2D.Double(19, 557, 442, 78));
        room(596, 6, 8, new double[] {-2.4, .7, 7.6}, new double[] {2.4, .7, 7.6}, new double[] {-5, .5, 4}, new double[] {5, .5, 4});
        torch(168, 578, .45); torch(312, 578, .45);
        for (double x : new double[] {91, 224, 357}) { h.rect(x - 3, 583, 38, 62, 0xFF3A332D); h.rect(x, 586, 32, 59, 0xFF0B0A0E); }
        if (map && Extras.routeMarkers) { glow(new Rectangle2D.Double(224, 586, 32, 70), 0, 0, 1, accent, 3); mid("Next door 12m", 240, 575, 13, accent); go("Map and routes", 220, 560, 40, 74); }
        if (map && Extras.doorMarkers) {
            glow(new Rectangle2D.Double(91, 586, 32, 70), 0, 0, 1, 0xFF4BE07A, 3); mid("Open", 107, 575, 13, 0xFF4BE07A);
            glow(new Rectangle2D.Double(357, 586, 32, 70), 0, 0, 1, 0xFFFF5252, 3); mid("Closed", 373, 575, 13, 0xFFFF8080);
            go("Door markers", 88, 560, 40, 74); go("Door markers", 354, 560, 40, 74);
        }
        if (on && Extras.bossMarkers && Extras.bossWorld) { at(426, 595, 1, false, () -> face(BOSS)); mid("Jailer 41m", 424, 621, 13, 0xFFE4D2FF); go("Miniboss markers", 392, 580, 68, 46); }
        h.g.setClip(clip);
    }

    // ---- Combat ----

    private void panel(double x, double y, double w, double height) { h.rect(x, y, w, height, 0xDB0D0E12); h.frame(x, y, w, height, 1, 0x33FFFFFF); }

    private void corners(double x, double y, double w, double height, double n, int c, double thick) {
        wire(x + "," + (y + n) + " " + x + "," + y + " " + (x + n) + "," + y, thick, c);
        wire((x + w - n) + "," + y + " " + (x + w) + "," + y + " " + (x + w) + "," + (y + n), thick, c);
        wire((x + w) + "," + (y + height - n) + " " + (x + w) + "," + (y + height) + " " + (x + w - n) + "," + (y + height), thick, c);
        wire((x + n) + "," + (y + height) + " " + x + "," + (y + height) + " " + x + "," + (y + height - n), thick, c);
    }

    private void bolt(double x0, double y0, double x1, double y1) {
        for (int i = 0; i < 9; i++) {
            double t = i / 8.0, z = 4 + t * 8, x = x0 + (x1 - x0) * t + (i % 2 == 0 ? -3 : 3) * (1 - t), y = y0 + (y1 - y0) * t;
            h.rect(x - z / 2, y - z / 2, z, z, a(0xB07CFF, .35 + t * .65));
        }
        h.rect(x1 - 12, y1 - 12, 24, 24, 0x4DB07CFF); h.rect(x1 - 8, y1 - 8, 16, 16, 0xFFB07CFF); h.rect(x1 - 4, y1 - 4, 8, 8, WHITE);
    }

    /** All of these but the bow aim line are things NIC does, so they stay when the graphics are off. */
    private void combat() {
        room(311, 3.2, 6, new double[] {-2.35, 1, 5.4}, new double[] {2.35, 1, 5.4}, new double[] {0, 2, 2});
        rects("196 260 88 118 4a4038 204 268 72 110 0c0b10");
        torch(146, 268, 1); torch(334, 268, 1);
        edges(0x050408, .72);
        shift(112);
        shade(138, 352, 34); at(138, 352, 5, true, this::goblin);
        shade(240, 372, 54); at(240, 372, 6, true, () -> man(RED));
        at(240, 372, 6, false, () -> rects("-9.6 -27.5 1.8 13 dbe7f8 -8.6 -27.5 .8 13 8aa2c8 -11.2 -14.5 5 1.6 e8b84a -9.6 -12.9 1.8 3.6 6b4526"));
        if (Extras.clicker && Extras.clickerTargetOnly) { corners(176, 172, 122, 208, 20, accent, 3); go("Only on a target", 176, 172, 122, 30); }
        if (Combat.wand) {
            poly("176,560 186,476 214,476 222,560", 0xFF7A2F38); box(186, 462, 26, 26, 0xFFC99570); box(195, 428, 8, 44, 0xFF5B3A22); box(190, 416, 18, 16, 0xFFA873FF);
            bolt(203, 408, 220, 318);
            go("Auto wand", 180, 400, 44, 160);
            if (Combat.mobs) { bolt(190, 408, 142, 300); go("Target mobs", 126, 286, 40, 100); }
        }
        // Bow
        poly("352,446 378,436 480,520 480,560 420,560", 0xFF3E5A3A); poly("352,446 420,560 436,560 364,442", 0x1FFFFFFF);
        wire("405,352 442,456 405,556", 2, 0xFFE6E2D6);
        for (int y = 350; y < 560; y += 10) box(Math.round((345 + Math.pow((y - 450) / 100.0, 2) * 56) / 5) * 5, y, 15, 11, Math.abs(y - 450) < 24 ? 0xFF4A3020 : 0xFF8A5A2E);
        box(340, 436, 26, 34, 0xFFC99570); poly("322,438 442,453 442,458 322,443", 0xFFA98250); poly("308,438 326,431 324,449", 0xFFD5DEE6); poly("428,446 446,448 446,463 428,461", 0xFFE9E4D8);
        go("Bow aim line", 308, 350, 140, 210);
        if (on && Extras.bowAim) {
            if (Extras.bowLine) for (int i = 1; i < 17; i++) {
                double t = i / 17.0, q = 1 - t, z = 8 - t * 4, x = q * q * 308 + 2 * q * t * 285 + t * t * 240, y = q * q * 436 + 2 * q * t * 200 + t * t * 288;
                h.rect(x - z / 2 - 1, y - z / 2 - 1, z + 2, z + 2, 0x80000000); h.rect(x - z / 2, y - z / 2, z, z, WHITE);
            }
            if (Extras.bowLanding) {
                h.rect(229, 277, 22, 22, 0x4D46E06A); h.frame(228, 276, 24, 24, 3, 0xFF46E06A); h.rect(237, 285, 6, 6, WHITE);
                panel(312, 282, 82, 24); middle("Likely hit", 353, 299, 13, true, 0xFF7DF29A); go("Landing marker", 228, 276, 166, 30);
            }
        }
        // Crosshair and triggerbot
        boolean lock = Extras.triggerbot;
        crosshair(240, 250, lock ? 0xFFFF4545 : WHITE);
        go("Triggerbot", 221, 231, 38, 38);
        if (lock) {
            corners(219, 229, 42, 42, 10, 0xFFFF4545, 3);
            double fill = 36 * Extras.triggerCharge / 100.0;
            panel(312, 196, 134, 74); h.rect(322, 206, 36, 36, 0xFF24262E); h.rect(322, 242 - fill, 36, fill, 0xFFFF4545); h.frame(322, 206, 36, 36, 2, WHITE);
            plain("Locked", 368, 229, 13, true, WHITE); plain("Attacks at " + Extras.triggerCharge + "%", 322, 260, 13, false, WHITE);
            go("Trigger at charge", 312, 196, 134, 74);
        }
        if (Extras.autoBlock) {
            poly("28,384 134,368 146,560 22,560", 0xFF8D97A3); poly("38,398 126,384 135,560 33,560", 0xFF76502C);
            poly("66,393 69,393 66,560 62,560", 0xFF4A3019); poly("96,389 99,388 104,560 100,560", 0xFF4A3019); poly("126,384 134,368 146,560 135,560", 0xFF4F5863); poly("28,384 134,368 135,375 28,391", 0xFFE4EAF0);
            box(68, 436, 34, 40, 0xFFAEB8C4); h.rect(79, 444, 12, 24, 0xFFD34B4B); h.rect(73, 450, 24, 12, 0xFFD34B4B);
            panel(34, 502, 100, 24); middle("Shield ready", 84, 519, 13, true, WHITE);
            go("Block when attacked", 22, 368, 124, 192);
        }
        if (Extras.clicker) {
            double w = 164, x = 158, mark = x + w * Extras.clickerCharge / 100.0;
            panel(148, 474, 184, 66); h.rect(x, 498, w, 12, 0xFF2A2D36); h.rect(x, 498, mark - x, 12, accent); h.rect(x, 498, mark - x, 3, 0x59FFFFFF); h.rect(mark - 1.5, 494, 3, 20, WHITE);
            plain(Extras.clickerHold ? "Hold" : "Toggle", x, 491, 15, true, WHITE); end("Auto clicker", x + w, 491, 13, false, 0xFFC8CCD6);
            plain("At " + Extras.clickerCharge + "%", x, 530, 13, false, WHITE);
            String key = Extras.clickerKey != 0 ? "Key " + key(Extras.clickerKey) : Extras.clickerHold ? "Attack button" : "No key set";
            end(key, x + w, 530, 13, false, Extras.clickerKey == 0 && !Extras.clickerHold ? 0xFFFFC24D : 0xFFC8CCD6);
            go("Auto clicker", 148, 474, 184, 22); go("Click at charge", 148, 496, 184, 20); go("Clicker key", 148, 518, 184, 22); go("Clicker mode", 148, 476, 60, 18);
        }
        shift(-112);
        if (Combat.heal) { // the example is at 38%
            boolean now = 38 < Combat.threshold;
            double w = 204, x = 32, mark = x + w * Combat.threshold / 100.0;
            if (now) { h.rect(14, 14, 240, 78, 0x2936E065); h.rect(17, 17, 234, 72, 0x4D36E065); }
            panel(20, 20, 228, 66);
            if (now) { h.frame(20, 20, 228, 66, 2, 0xFF4BF07A); end("Healing", 236, 39, 13, true, 0xFF6CF593); }
            plain("Health 38%", x, 39, 13, true, WHITE);
            h.rect(x, 46, w, 14, 0xFF2B1518); h.rect(x, 46, w * .38, 14, now ? 0xFF36D264 : 0xFFE04444); h.rect(x, 46, w * .38, 4, 0x4DFFFFFF); h.rect(mark - 1.5, 42, 3, 22, WHITE);
            plain("Heals below " + Combat.threshold + "%", x, 78, 13, false, 0xFFC9F7D5);
            go("Auto heal", 20, 20, 228, 24); go("Heal below", 20, 44, 228, 42);
        }
        if (Combat.guard) {
            panel(318, 20, 142, 66);
            poly("330,32 342,28 354,32 354,50 342,62 330,50", 0xFF9AA6B4); poly("342,28 354,32 354,50 342,62", 0xFF5F6B79);
            plain("Blocking", 364, 40, 13, true, WHITE); plain(Combat.duration + " ms", 364, 58, 13, false, accent);
            h.rect(330, 68, 118, 8, 0xFF2A2D36); h.rect(330, 68, 118 * Combat.duration / 2000.0, 8, accent);
            go("Auto block", 318, 20, 142, 26); go("Block duration", 318, 46, 142, 40);
        }
    }

    // ---- Loot and Chests ----

    /** An item in a slot. crowns -1 is a crafting material. */
    private record Thing(int slot, String icon, int tier, int crowns) { }
    private static final List<Thing> BODY = List.of(new Thing(0, "sword", 2, 64), new Thing(2, "bones", 0, 2), new Thing(3, "potion", 1, 14), new Thing(5, "helmet", 1, 28), new Thing(7, "cloth", 0, -1), new Thing(9, "ring", 3, 96),
            new Thing(10, "scroll", 2, 8), new Thing(12, "gem", 2, -1), new Thing(13, "bow", 1, 19), new Thing(15, "cloth", 1, -1), new Thing(17, "scroll", 0, 6), new Thing(19, "potion", 0, 11), new Thing(21, "sword", 0, 9),
            new Thing(23, "bow", 4, 240), new Thing(25, "helmet", 2, 45), new Thing(26, "gem", 1, -1));

    private static boolean takes(Thing t) {
        if (t.crowns < 0) return Loot.takeCraftingMaterials && t.tier >= Loot.materialTier.ordinal();
        return t.crowns >= Loot.minimum || Loot.override && t.tier >= Loot.tier.ordinal();
    }

    private void slot(double x, double y) {
        h.rect(x, y, 44, 44, 0xFF11141A); h.rect(x + 1, y + 1, 42, 42, 0xFF2B313B); h.rect(x + 1, y + 1, 42, 2, 0xFF1B2028); h.rect(x + 1, y + 1, 2, 42, 0xFF1B2028); h.rect(x + 2, y + 41, 41, 2, 0xFF3D4552);
    }

    private void mark(double x, double y) { h.rect(x + 2, y + 2, 40, 40, a(accent, .24)); h.frame(x + 1, y + 1, 42, 42, 2.5, accent); }

    private void crown(double x, double y) { h.poly(0xFFFFCB45, x, y, x + 2.5, y + 3, x + 4.5, y - 1, x + 6.5, y + 3, x + 9, y, x + 9, y + 7, x, y + 7); }

    private void badge(double x, double y, String s, int c, double w) { h.rect(x, y, w, 16, 0xFF0B0D11); h.frame(x, y, w, 16, 1.5, c); middle(s, x + w / 2, y + 12.8, 13, true, WHITE); }

    private void window(double x, double y, double w, double height) {
        h.rect(x + 5, y + 6, w, height, 0x66000000); h.rect(x, y, w, height, 0xFF0C0F14); h.rect(x + 1, y + 1, w - 2, height - 2, 0xFF4A5361); h.rect(x + 3, y + 3, w - 4, height - 4, 0xFF171B22); h.rect(x + 3, y + 3, w - 6, height - 6, 0xFF222832);
    }

    private void price(double x, double y, int crowns) {
        String s = String.valueOf(crowns);
        crown(x + 41 - Hd.width(s, 13, true) - 12, y + 30);
        end(s, x + 41, y + 37, 13, true, WHITE);
    }

    private void thing(Thing t, double x, double y) {
        item(t.icon, RARITY[t.tier], x + 11, y + 3, .95);
        h.rect(x + 3, y + 39, 38, 3, RARITY[t.tier]);
        if (t.crowns < 0) end("MAT", x + 41, y + 37, 13, true, 0xFFC9D1DC); else price(x, y, t.crowns);
    }

    private void downArrow(double x, double y) { h.poly(0xFF0B0D11, x - 10, y - 2, x + 10, y - 2, x, y + 11); h.poly(accent, x - 7, y, x + 7, y, x, y + 8); }

    private static String tierText(Tier t) { return t == Tier.COMMON ? "Every rarity" : t == Tier.RARE ? "Rare and up" : t.label + " and up"; }

    private void rule(String title, double x, double y, double w, String name, String value, int color) {
        window(x, y, w, 52);
        h.rect(x + 3, y + 3, 5, 46, color);
        plain(name, x + 16, y + 20, 13, false, GREY); plain(value, x + 16, y + 40, 14, true, WHITE);
        go(title, x, y, w, 52);
    }

    private void loot() {
        boolean auto = Loot.mode == Loot.Mode.AUTO, smart = Loot.mode == Loot.Mode.SMART, active = auto || smart, swap = Extras.lootSwap && smart;
        List<Thing> queue = BODY.stream().filter(SceneA::takes).sorted(Comparator.comparingInt(Thing::crowns).reversed()).toList();
        bricks(0, 672);
        torch(14, 150, 1.1); torch(466, 150, 1.1);
        window(30, 14, 420, 64);
        double step = 1000.0 / Math.max(1, Loot.cps);
        if (auto) {
            double k = 396 / 2000.0, at = Loot.firstDelay;
            plain("Wait " + Loot.firstDelay + " ms", 42, 33, 13, false, 0xFFC9D1DC); middle(Loot.cps + " per second", 240, 33, 13, true, WHITE); end(Loot.randomDelay == 0 ? "No random delay" : "Up to +" + Loot.randomDelay + " ms", 438, 33, 13, false, 0xFFC9D1DC);
            h.rect(42, 40, 396, 16, 0xFF0F1217); h.rect(42, 40, at * k, 16, 0xFF5A6473);
            double[] late = {.6, .25, .9, .45, .75, .1};
            for (int i = 0; at <= 1980; i++) {
                double from = at + step, wait = Loot.randomDelay * late[i % 6];
                if (wait > 0 && from < 2000) h.rect(42 + from * k, 45, Math.min(wait, 2000 - from) * k, 6, 0xBFFFCB45);
                h.rect(42 + at * k, 40, 4, 16, accent);
                at = from + wait;
            }
            plain("0 s", 42, 71, 13, false, GREY); middle("1 s", 240, 71, 13, false, GREY); end("2 s", 438, 71, 13, false, GREY);
            go("First click delay", 42, 18, 110, 20); go("Clicks per second", 160, 18, 160, 20); go("Random delay", 320, 18, 118, 20); go("Auto Loot", 42, 40, 396, 34);
        } else if (smart) {
            int b = Loot.button;
            rects("48 20 32 50 0c0f14 50 22 28 46 d5dbe3 66 22 12 46 a8b1bd");
            h.rect(50, 22, 13, 20, b == 1 ? accent : 0xFFEDF1F5); h.rect(65, 22, 13, 20, 0xFFBCC5D0); h.rect(50, 42, 28, 2, 0xFF4A5361); h.rect(63, 22, 2, 20, 0xFF4A5361);
            h.rect(60, 25, 8, 14, 0xFF0C0F14); h.rect(61, 26, 6, 12, b == 2 ? accent : 0xFF4A5361);
            h.rect(43, 44, 8, 11, 0xFF0C0F14); h.rect(44, 45, 6, 9, b == 5 ? accent : 0xFF7C8796); h.rect(43, 55, 8, 11, 0xFF0C0F14); h.rect(44, 56, 6, 9, b == 4 ? accent : 0xFF7C8796);
            plain(Loot.name() + (b < 3 ? " click" : ""), 94, 41, 16, true, WHITE); plain("takes one stack, best first", 94, 61, 13, false, GREY);
            end(queue.size() + " of " + BODY.size(), 438, 41, 16, true, WHITE); end("items wanted", 438, 61, 13, false, GREY);
            go("Mouse button", 40, 18, 250, 56); go("Smart Loot", 300, 18, 140, 56);
        } else {
            middle("Smart Loot and Auto Loot are off", 240, 41, 15, true, WHITE); middle(Loot.available ? "You move every item yourself" : "They need Ravengard Plus", 240, 61, 13, false, GREY);
            go("Smart Loot", 30, 14, 210, 64); go("Auto Loot", 240, 14, 210, 64);
        }

        window(30, 84, 420, 378);
        plain("Dead Body", 42, 105, 15, true, WHITE);
        String prices = Loot.available ? "Ravengard Plus prices" : "Ravengard Plus missing";
        crown(438 - Hd.width(prices, 13, false) - 15, 96); end(prices, 438, 105, 13, false, GREY);
        go("Ravengard Plus", 280, 90, 160, 20);
        double top = 112, bag = 268;
        for (int i = 0; i < 27; i++) slot(42 + i % 9 * 44, top + i / 9 * 44);
        for (int i = 0; i < 36; i++) slot(42 + i % 9 * 44, bag + i / 9 * 44 + (i > 26 ? 8 : 0));
        for (Thing t : BODY) {
            double x = 42 + t.slot % 9 * 44, y = top + t.slot / 9 * 44;
            int place = queue.indexOf(t);
            boolean want = active && place >= 0;
            if (want) mark(x, y);
            faded(active && !want ? .32 : 1, () -> thing(t, x, y));
            if (want && smart && place < 3) badge(x + 1, y + 1, String.valueOf(place + 1), accent, 15);
            if (want && auto) downArrow(x + 11, y + 5);
            go(t.crowns < 0 ? "Crafting materials" : t.crowns >= Loot.minimum ? "Minimum crowns" : "Rarity override", x, y, 44, 44);
        }
        // Full with swapping on, otherwise a few stacks
        String[] kinds = {"sword", "potion", "helmet", "scroll", "bow", "ring", "gem"};
        for (int i = 0; i < 36; i++) {
            if (i == 4 || !swap && !(i < 3 || i > 26 && i < 32)) continue;
            int c = RARITY[i % 5 == 0 ? 2 : i % 2];
            double x = 42 + i % 9 * 44, y = bag + i / 9 * 44 + (i > 26 ? 8 : 0);
            item(kinds[(i * 3 + i / 9) % 7], c, x + 10, y + 8, 1); h.rect(x + 3, y + 39, 38, 3, c);
        }
        if (swap) thing(new Thing(0, "bones", 0, 1), 218, bag);
        plain(swap ? "Inventory full" : "Inventory", 42, 261, 13, false, swap ? 0xFFFFCB45 : 0xFFC9D1DC);
        go("Swap when full", 42, 248, 396, 190);
        if (swap && !queue.isEmpty()) {
            for (int pass = 0; pass < 2; pass++) {
                int c = pass == 0 ? 0xFF0B0D11 : WHITE;
                double w = pass == 0 ? 8 : 4;
                wire("229,284 229,224", w, c); wire("284,238 284,256 251,256 251,270", w, c);
                if (pass == 0) { poly("215,227 243,227 229,207", c); poly("237,267 265,267 251,287", c); } else { poly("220,225 238,225 229,212", c); poly("242,269 260,269 251,282", c); }
            }
            badge(160, 247, "Click 1", WHITE, 54); badge(296, 247, "Click 2", WHITE, 54);
        }

        rule("Looter filter", 30, 470, 136, "Minimum", Loot.minimum == 0 ? "Any price" : Loot.minimum + " crowns", 0xFFFFCB45);
        rule("Rarity override", 172, 470, 136, "Always take", Loot.override ? tierText(Loot.tier) : "Off", Loot.override ? RARITY[Loot.tier.ordinal()] : 0xFF4A5361);
        rule("Crafting materials", 314, 470, 136, "Materials", Loot.takeCraftingMaterials ? tierText(Loot.materialTier) : "Skipped", Loot.takeCraftingMaterials ? RARITY[Loot.materialTier.ordinal()] : 0xFF4A5361);

        window(30, 530, 420, 108);
        plain(active ? smart ? "Taken click by click" : "Taken in this order" : "Nothing is taken by itself", 42, 551, 14, true, active ? WHITE : GREY);
        end(active ? queue.size() + " stacks" : "", 438, 551, 13, false, GREY);
        for (int i = 0; i < 9; i++) {
            double x = 42 + i * 44, y = 562;
            slot(x, y);
            if (!active || i >= queue.size()) continue;
            thing(queue.get(i), x, y);
            String when = smart ? String.valueOf(i + 1) : String.format(java.util.Locale.ROOT, "%.1f s", (Loot.firstDelay + i * (step + Loot.randomDelay / 2.0)) / 1000);
            middle(when, x + 22, y + 61, 13, false, 0xFFC9D1DC);
        }
        go(auto ? "Auto Loot" : "Smart Loot", 30, 530, 420, 108);
    }

    private void chest(double x, double y, boolean open) {
        h.rect(x - 4, y + 56, 82, 8, 0x66000000);
        if (open) { h.rect(x + 4, y - 18, 64, 30, 0xFF5B371B); h.rect(x + 7, y - 15, 58, 24, 0xFF3A2210); h.rect(x + 4, y - 18, 64, 3, 0xFFA87038); h.poly(0xFF0B0806, x + 4, y + 12, x + 68, y + 12, x + 72, y + 26, x, y + 26); }
        else { h.poly(0xFFC08446, x + 8, y, x + 64, y, x + 72, y + 12, x, y + 12); h.rect(x, y + 12, 72, 14, 0xFF9A6430); h.rect(x, y + 24, 72, 2, 0xFF3A2210); }
        h.rect(x, y + 26, 72, 34, 0xFF87552A); h.rect(x + 44, y + 26, 28, 34, 0x2E000000); h.rect(x, y + 42, 72, 2, 0xFF5B371B); h.rect(x, y + 26, 72, 2, 0xFFA87038);
        double band = open ? 26 : 12;
        h.rect(x, y + band, 7, 60 - band, 0xFF59616D); h.rect(x + 65, y + band, 7, 60 - band, 0xFF3E4550);
        if (!open) { h.rect(x + 31, y + 20, 10, 13, 0xFFE3B341); h.rect(x + 36, y + 20, 5, 13, 0xFF9C7420); h.rect(x + 35, y + 25, 2, 5, 0xFF241503); }
    }

    private static Path2D chestEdge(double x, double y, boolean open) {
        return open ? Hd.path(true, x + 4, y - 18, x + 68, y - 18, x + 68, y + 12, x + 72, y + 26, x + 72, y + 60, x, y + 60, x, y + 26, x + 4, y + 12)
                : Hd.path(true, x, y + 12, x + 8, y, x + 64, y, x + 72, y + 12, x + 72, y + 60, x, y + 60);
    }

    private void corpse(double x, double y) {
        at(x, y, 1, false, () -> rects("-4 24 140 8 66000000 0 0 28 28 c99b78 0 0 8 28 4a3020 0 20 28 8 33000000 16 7 4 4 2a1a10 16 17 4 4 2a1a10 28 2 46 26 7c2f35 28 18 46 10 571e24 34 8 38 8 a5474e 64 8 10 8 c99b78 74 2 48 26 34405a 74 15 48 13 242d42 122 2 10 26 3b2a1e"));
    }

    /** A container with its ESP outline. Opened ones lose it when they are hidden. */
    private void container(Path2D edge, boolean esp, int color, double x, double y, boolean opened) {
        if (opened && Opened.hide && on) { dash(edge, 1.5, 0x99C9D1DC, 5, 4, 0); mid("Opened, outline hidden", x, y, 13, GREY); }
        else {
            if (on && esp) { h.fill(edge, a(color, .14)); glow(edge, 0, 0, 1, color, 2.5); }
            if (opened) mid("Opened", x, y, 13, WHITE);
        }
        if (opened) go("Opened containers", x - 70, y - 14, 140, 18);
    }

    private void chests() {
        bricks(0, 146);
        h.rect(0, 146, 480, 526, 0xFF1A1C22);
        double[] rows = {146, 162, 184, 212, 248, 292, 346, 412, 490, 580, 680};
        for (int r = 0; r < 10; r++) for (int c = -6; c < 6; c++) {
            double y0 = rows[r], y1 = rows[r + 1], w0 = 48 + (y0 - 146) * .32, w1 = 48 + (y1 - 146) * .32;
            Path2D tile = Hd.path(true, 240 + c * w0, y0, 240 + (c + 1) * w0, y0, 240 + (c + 1) * w1, y1, 240 + c * w1, y1);
            h.fill(tile, (r + c & 1) == 0 ? 0xFF2B2E36 : 0xFF33363F); h.stroke(tile, 1.5, 0xFF15171C);
        }
        torch(150, 58, 1.1); torch(330, 58, 1.1);
        light(240, 190, 210, 0xFF9C38);
        boolean esp = Chests.enabled, dead = Prefs.enabled && Prefs.dead;
        chest(48, 150, false); container(chestEdge(48, 150, false), esp, Palette.CHEST.rgb, 0, 0, false);
        chest(204, 116, false); container(chestEdge(204, 116, false), esp, Palette.CHEST.rgb, 0, 0, false);
        chest(360, 150, true); container(chestEdge(360, 150, true), esp, Palette.CHEST.rgb, 390, 230, true);
        corpse(174, 272); container(Hd.path(true, 174, 272, 202, 272, 202, 274, 306, 274, 306, 300, 174, 300), dead, Palette.CORPSE.rgb, 240, 322, true);
        if (on && !esp) { mid("Chest ESP is off", 162, 32, 13, WHITE); go("Chest ESP", 90, 18, 144, 18); }
        if (on && !dead) { mid("Corpse ESP is off", 320, 32, 13, WHITE); go("Corpse ESP", 250, 18, 144, 18); }

        // Price filter
        window(30, 344, 420, 294);
        plain(Loot.minimum == 0 ? "Takes any price" : "Takes " + Loot.minimum + " crowns and up", 42, 367, 14, true, WHITE);
        end(Loot.override ? Loot.tier == Tier.COMMON ? "Always every rarity" : "Always " + tierText(Loot.tier).toLowerCase(java.util.Locale.ROOT) : "No rarity override", 438, 367, 14, true, Loot.override ? RARITY[Loot.tier.ordinal()] : GREY);
        go("Minimum crowns", 36, 350, 200, 24); go("Override rarity", 240, 350, 204, 24);
        List<Thing> priced = BODY.stream().filter(t -> t.crowns >= 0).sorted(Comparator.comparingInt(Thing::crowns).reversed()).toList();
        for (boolean want : new boolean[] {true, false}) {
            List<Thing> list = priced.stream().filter(t -> takes(t) == want).toList();
            double y = want ? 397 : 519;
            plain(want ? "Taken" : "Left behind", 42, y, 13, true, want ? WHITE : GREY); end(list.size() + " of " + priced.size(), 438, y, 13, false, GREY);
            for (int i = 0; i < 18; i++) {
                double x = 42 + i % 9 * 44, top = y + 8 + i / 9 * 44;
                slot(x, top);
                if (i >= list.size()) continue;
                Thing t = list.get(i);
                boolean price = t.crowns >= Loot.minimum;
                if (want && price) mark(x, top);
                else if (want) h.frame(x + 1, top + 1, 42, 42, 2.5, RARITY[t.tier]); // only its rarity gets it in
                faded(want ? 1 : .45, () -> thing(t, x, top));
                go(want && !price ? "Rarity override" : "Looter filter", x, top, 44, 44);
            }
        }
    }

    // ---- Alerts ----

    /** Big title that always stays inside the picture. */
    private void title(String s, double y, double size, int c) {
        double w = Hd.width(s, size, true);
        double fit = Math.max(13, w > 430 ? size * 430 / w : size);
        mid(Hd.fit(s, 440, fit, true), 240, y, fit, c);
    }

    private void sound(String title, String s, double x, double y, int c, int waves) {
        double w = Hd.width(s, 13, true) + 24, l = x - w / 2;
        at(l, y - 12, 1, false, () -> {
            h.stroke(points(true, "1,5 4,5 9,1 9,15 4,11 1,11"), 3, INK); poly("1,5 4,5 9,1 9,15 4,11 1,11", c);
            if (waves > 0) wire("11,5 13,8 11,11", 2, c);
            if (waves > 1) wire("14,3 17,8 14,13", 2, c);
        });
        left(s, l + 24, y, 13, WHITE);
        go(title, l, y - 14, w, 18);
    }

    private void heart(double x, double y, int half, int color) {
        at(x, y, 1, false, () -> {
            Path2D whole = points(true, "1,0 5,0 5,1 7,1 7,0 11,0 11,1 12,1 12,6 11,6 11,7 10,7 10,8 9,8 9,9 8,9 8,10 7,10 7,11 5,11 5,10 4,10 4,9 3,9 3,8 2,8 2,7 1,7 1,6 0,6 0,1 1,1");
            h.stroke(whole, 2.5, INK); h.fill(whole, 0xFF2B1518);
            if (half == 2) h.fill(whole, color);
            if (half == 1) { Shape clip = h.g.getClip(); h.g.clip(new Rectangle2D.Double(0, 0, 6, 12)); h.fill(whole, color); h.g.setClip(clip); }
            if (half > 0) h.rect(2, 2, 2, 2, 0xBFFFFFFF);
        });
    }

    private void alerts() {
        boolean low = Alerts.enabled, arena = ArenaAlerts.enabled();
        int orange = 0xFFFFA030, red = 0xFFFF5555, maximum = net.minecraft.client.Minecraft.getInstance() == null ? 20 : Alerts.maximum(), hp = Math.min(Alerts.hp, maximum);
        room(258, 5, 7, new double[] {-1.2, 1.9, 6.6}, new double[] {1.2, 1.9, 6.6}, new double[] {-4, 1.5, 3}, new double[] {4, 1.5, 3});
        torch(199, 195, .75); torch(281, 195, .75);
        edges(0x050409, .72);
        if (low && on && Extras.healthTitle) edges(Palette.ALERT.rgb, .35);
        shade(92, 318, 19); at(92, 318, 2, true, () -> man(KNIGHT)); shade(136, 318, 19); at(136, 318, 2, true, () -> man(RED));
        at(92, 318, 2, false, () -> { wire("6.5,-11.5 15.5,-26.5", 2.6, INK); wire("7.5,-13.2 15.1,-25.8", 1.5, 0xFFDBE7F8); });
        at(136, 318, 2, false, () -> { wire("-6.5,-11.5 -15.5,-26.5", 2.6, INK); wire("-7.5,-13.2 -15.1,-25.8", 1.5, 0xFFDBE7F8); });
        shade(365, 322, 24); at(365, 322, 2.5, true, this::mimic);

        if (arena) {
            if (on && Extras.arenaTitle) { title("PLAYER JOINED THE ARENA", 40, 24, red); mid("Moss_Knight, Hunter 38", 240, 60, 14, WHITE); }
            if (on && Extras.arenaPanel) {
                h.rect(12, 74, 172, 58, 0xB0000000);
                left("Outside risk (last seen):", 20, 90, 13, red); left("Tollan, 12s ago", 20, 107, 13, WHITE); left("Verdane, 40s ago", 20, 124, 13, WHITE);
            }
            go("Arena alerts", 12, 18, 456, 46); go("Arena alerts", 12, 74, 172, 58);
        }
        if (Extras.fightAlert) {
            if (on && Extras.fightMarker) {
                diamond(114, 164, 17, orange); h.line(106, 156, 122, 172, 3, WHITE); h.line(122, 156, 106, 172, 3, WHITE);
                mid("Ashwick, Tollan 34m", 114, 204, 13, orange);
            }
            if (on && Extras.fightTitle) { mid("FIGHT NEARBY", 114, 232, 19, orange); mid("34m to your left", 114, 248, 13, WHITE); }
            go("Fight nearby", 40, 150, 150, 170);
        }
        if (Extras.rareTracker) {
            if (on && Extras.rareMarker) {
                diamond(365, 164, 17, GOLD); h.rect(363, 154, 4, 12, 0xFF201400); h.rect(363, 169, 4, 4, 0xFF201400);
                mid("Mini Mimic 21m", 365, 204, 13, GOLD);
            }
            if (on && Extras.rareTitle) { mid("Mini Mimic!", 365, 232, 19, GOLD); mid("21m NE", 365, 248, 13, WHITE); }
            if (Extras.rareSound) sound("Rare creature sound", "Bell", 365, 268, GOLD, 2);
            go("Rare creatures", 290, 150, 150, 100);
        }
        if (Extras.partyRequests) {
            int c = 0xFF7FD9FF;
            if (on && Extras.partyTitle) { mid("Tollan needs", 336, 92, 19, c); mid("40x Iron Ingot, you have 12", 336, 110, 13, WHITE); }
            h.rect(188, 118, 288, 18, 0x90000000); plain("[Party] Tollan needs 40x Iron Ingot. You have 12.", 194, 131.5, 12, false, c);
            go("Party material requests", 190, 74, 282, 62);
        }
        crosshair(240, 292, WHITE);
        if (Extras.gearAlert) {
            if (on && Extras.gearAlertTitle) { title("FULL BLUE NEARBY", 362, 30, RARITY[2]); mid("Ashwick, 24m ahead", 240, 381, 14, WHITE); }
            if (Extras.gearAlertSound) sound("Full blue sound", "Bell", 240, 400, RARITY[2], 2);
            go("Full blue nearby", 60, 336, 360, 48);
        }
        if (low) {
            int c = Palette.ALERT.rgb;
            if (on && Extras.healthTitle) title(Alerts.title, 440, 34, c);
            if (Alerts.sound) sound("Alert sound", Alerts.tones[Alerts.tone], 240, 460, c, 2);
            go("Alert title", 40, 410, 400, 36);
        }
        if (Pickup.enabled) {
            int tier = Pickup.threshold.ordinal(), c = RARITY[tier];
            String name = Pickup.threshold.label + ": " + new String[] {"Iron Sword", "Oak Blade", "Frostbite Blade"}[tier];
            if (on && Pickup.show) title(Pickup.title, 498, 28, Palette.PICKUP.rgb);
            double w = Hd.width(name, 14, true) + 28, x = 240 - w / 2;
            h.rect(x - 3, 505, 24, 22, 0xE608070B); h.rect(x - 3, 524, 24, 3, c); item("sword", c, x, 506, .75);
            left(name, x + 28, 521, 14, c);
            if (Pickup.sound) sound("Pickup sound", Alerts.tones[Pickup.tone] + ", " + Pickup.volume + "%", 240, 545, Palette.PICKUP.rgb, Pickup.volume > 50 ? 2 : Pickup.volume > 0 ? 1 : 0);
            go("Pickup title", 60, 472, 360, 30); go("Pickup rarity", x - 3, 505, w + 6, 22);
        }

        // Health and hotbar
        double have = low ? Math.max(1, hp - 1) : 20;
        double full = Math.max(20, Math.min(maximum, 40)), scale = maximum > 40 ? 40.0 / maximum : 1;
        for (int i = 0; i < full / 2; i++) heart(69 + i % 10 * 17, i < 10 ? 574 : 559, (int) Math.clamp(Math.ceil(have * scale) - i * 2, 0, 2), low ? 0xFFFF2B3A : 0xFFB3303A);
        if (low) { end("Warns below " + hp + " HP", 411, 584, 14, true, WHITE); go("Health threshold", 240, 568, 176, 20); }
        go("Health warning", 67, 556, 172, 32);
        h.rect(67, 594, 346, 42, 0xEB08070B);
        for (int i = 0; i < 9; i++) { h.rect(70 + i * 38, 597, 36, 36, 0xFF34323D); h.rect(70 + i * 38, 597, 36, 2, 0x24FFFFFF); h.rect(70 + i * 38, 631, 36, 2, 0x59000000); }
        h.frame(67.5, 594.5, 41, 41, 3, WHITE);
        item("sword", RARITY[2], 75, 602, 1.1); item("shield", 0xFF4D7FC4, 113, 602, 1.1); item("potion", 0xFFE23B4E, 379, 602, 1.1);
        if (on && Extras.potionReminder) {
            h.frame(374, 597, 36, 36, 2.5, 0xFFFF9AA4); end("1", 407, 630, 13, true, WHITE);
            mid("Only 1 healing potion in your hotbar, bring 3", 240, 655, 14, 0xFFFF9AA4);
            go("Healing potion reminder", 60, 594, 360, 66);
        }
    }
}
