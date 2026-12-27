package snowrain.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.targethealth.client.Extras;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** Live preview pictures for /nic: lists, bars, view, style, Kuudra, Snowtris, chat, keys and salvage. */
final class SceneB {
    private static final int WHITE = 0xFFFFFFFF, DIM = 0xFFA3ACB4, BG = 0xFF0C0F12, BLACK = 0xFF000000, RED = 0xFFFF6B5E, BOX = 0xFF161B20, EDGE = 0xFF3A434B;
    private static final int RARE = 0xFF2E81E3, STAR = 0xFFFFD75E;
    // Only used while draw runs, which is always on the render thread
    private static Hd h;
    private static Hot hot;
    private static int accent, onAccent;

    static void draw(Hd canvas, int page, Hot target) {
        h = canvas;
        hot = target;
        accent = Hd.theme().accent();
        onAccent = Hd.theme().onAccent();
        AffineTransform at = h.g.getTransform();
        Shape clip = h.g.getClip();
        try {
            switch (page) {
                case 1 -> kast();
                case 2 -> hud();
                case 3 -> style();
                case 4 -> keys();
                case 6 -> kuudra();
                case 7 -> zoom();
                case 8 -> chat();
                case 15 -> roster();
                case 18 -> bars();
                case 19 -> kill();
                case 21 -> flux();
                case 23 -> salvage();
                default -> { }
            }
        } finally {
            h.g.setTransform(at);
            h.g.setClip(clip);
            h.g.setComposite(AlphaComposite.SrcOver);
        }
    }

    // ---- small drawing helpers ----

    private static int mix(int a, int b, double t) {
        int r = 0xFF;
        for (int s = 16; s >= 0; s -= 8) r = r << 8 | (int) Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t);
        return r;
    }

    private static int alpha(int c, double a) { return c & 0xFFFFFF | (int) Math.round(Math.clamp(a, 0, 1) * 255) << 24; }

    /** The same "random" number for the same i, so nothing flickers. */
    private static double rnd(int i) {
        double x = Math.sin(i * 127.1 + 11.7) * 43758.5453;
        return x - Math.floor(x);
    }

    private static void dashed(double x, double y, double w, double hh, int c) {
        h.g.setColor(new Color(c, true));
        h.g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{6, 4}, 0));
        h.g.draw(new Rectangle2D.Double(x, y, w, hh));
    }

    private static void path(double thick, int c, double... xy) { h.stroke(Hd.path(false, xy), thick, c); }

    private static void box(double x, double y, double w, double hh, int fill, int edge) {
        h.rect(x, y, w, hh, fill);
        h.frame(x, y, w, hh, 1.5, edge);
    }

    private static void tick(double x, double y, int c) { path(2.5, c, x, y + 6, x + 5, y + 11, x + 14, y); }

    private static void glow(double x, double y, double r, int c, double a) {
        h.g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) r, new float[]{0, 1}, new Color[]{new Color(alpha(c, a), true), new Color(alpha(c, 0), true)}));
        h.g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
    }

    private static void fade(double x, double y, double w, double hh, int top, int bottom) {
        h.g.setPaint(new GradientPaint(0, (float) y, new Color(top, true), 0, (float) (y + hh), new Color(bottom, true)));
        h.g.fill(new Rectangle2D.Double(x, y, w, hh));
    }

    private static Composite see(double a) {
        Composite old = h.g.getComposite();
        h.g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) a));
        return old;
    }

    private static void off() {
        double w = Hd.width("NIC graphics are off", 13, false) + 24;
        h.rect(240 - w / 2, 640, w, 24, 0xE00B0E11);
        h.center("NIC graphics are off", 240, 645, 13, false, 0xFFD5DBE0);
    }

    /** A game key code as text. The common ones here, so that short names fit on key caps. */
    private static String key(int code) {
        String s = CAPS.get(code);
        if (s != null || code == 0) return s == null ? "" : s;
        try {
            return InputConstants.Type.KEYBOARD.getOrCreate(code).getDisplayName().getString();
        } catch (LinkageError | RuntimeException e) {
            return "Key " + code;
        }
    }

    // ---- people and rooms ----

    private record Look(int body, int arm, int legs, int hat, int skin) { }
    private static final Look RED_MAN = new Look(0xFFA63B3B, 0xFF7D8790, 0xFF4C545C, 0xFF8F9AA4, 0xFFD9A47C), TEAL = new Look(0xFF2F8F86, 0xFF2A7A73, 0xFF4A3D5C, 0xFF4A2F1D, 0xFFD9A47C),
            BLUE = new Look(0xFF35558C, 0xFF7D8790, 0xFF3A4048, 0xFFC9A24A, 0xFFD9A47C), GOBLIN = new Look(0xFF6B4A2C, 0xFF5F9A3C, 0xFF4A3524, 0xFF4C7F30, 0xFF6FB048);

    private static void part(double x, double y, double w, double hh, int c) {
        h.rect(x, y, w, hh, c);
        h.rect(x + w * .68, y, w * .32, hh, mix(c, BLACK, .32));
        h.rect(x, y, w, .6, mix(c, WHITE, .28));
    }

    /** Blocky player with the feet at x, y. 16 wide and 32 high before scaling. */
    private static void man(double x, double y, double sx, double sy, Look c, boolean back) {
        AffineTransform old = h.g.getTransform();
        h.g.translate(x, y);
        h.g.scale(sx, sy);
        part(-4, -12, 4, 12, c.legs);
        part(0, -12, 4, 12, mix(c.legs, BLACK, .15));
        h.rect(-4, -3, 4, 3, 0xFF2A2420);
        h.rect(0, -3, 4, 3, 0xFF1E1916);
        part(-8, -24, 4, 12, c.arm);
        part(4, -24, 4, 12, mix(c.arm, BLACK, .15));
        h.rect(-8, -15, 4, 3, mix(c.skin, BLACK, .1));
        h.rect(4, -15, 4, 3, mix(c.skin, BLACK, .25));
        part(-4, -24, 8, 12, c.body);
        h.rect(-4, -14, 8, 1.4, 0xFF3A2A1C);
        h.rect(-.8, -14, 1.6, 1.4, 0xFFE0B354);
        part(-4, -32, 8, 8, back ? c.hat : c.skin);
        if (!back) {
            h.rect(-4, -32, 8, 3, c.hat);
            h.rect(-4, -29, 1, 3, c.hat);
            h.rect(3, -29, 1, 3, mix(c.hat, BLACK, .3));
            h.rect(-3, -28, 2, 1, WHITE);
            h.rect(-2, -28, 1, 1, 0xFF24384E);
            h.rect(1, -28, 2, 1, WHITE);
            h.rect(1, -28, 1, 1, 0xFF24384E);
            h.rect(-1, -25.6, 2, .8, 0xFF8C5A41);
        }
        h.rect(6.6, -33, 1.5, 17, 0xFFDFE8EE);
        h.rect(7.5, -33, .6, 17, 0xFF93A3B0);
        h.rect(5.2, -16.6, 4.4, 1.2, 0xFFD8A840);
        h.rect(6.7, -15.4, 1.3, 3, 0xFF5A3C22);
        h.g.setTransform(old);
    }

    private static final double[] SHORT = {.9, 1.1, 1.4, 1.8, 2.3, 3, 4, 5.2}, LONG = {.9, 1.15, 1.45, 1.85, 2.35, 3, 3.8, 4.8, 6.1, 7.8, 10, 13, 18};

    private static void quad(double x0, double y0, double d0, double x1, double y1, double d1, double x2, double y2, double d2, double x3, double y3, double d3, int c, double line) {
        Path2D p = Hd.path(true, x0 / d0, y0 / d0, x1 / d1, y1 / d1, x2 / d2, y2 / d2, x3 / d3, y3 / d3);
        h.fill(p, c);
        h.stroke(p, line, 0xFF090A0C);
    }

    /** Dungeon hallway in one-point perspective around 0, 0. */
    private static void hall(double w, double hh, double[] ds) {
        int n = ds.length - 1, k = 1;
        for (int i = 0; i < n; i++) {
            double a = ds[i], b = ds[i + 1], m = Math.sqrt(a * b), lit = i % 3 == 1 ? .34 : i % 3 == 2 ? .17 : .12, fog = .1 + .38 * i / n, line = 1.3 / m;
            for (int s = -1; s <= 1; s += 2) for (int r = 0; r < 6; r++) {
                double y = -hh + hh * r / 3, z = y + hh / 3, warm = lit * (r > 0 && r < 4 ? 1 : .5);
                double[] cut = r % 2 == 1 ? new double[]{a, m, b} : new double[]{a, b};
                for (int q = 0; q + 1 < cut.length; q++) quad(s * w, y, cut[q], s * w, y, cut[q + 1], s * w, z, cut[q + 1], s * w, z, cut[q],
                        tone(s < 0 ? 0xFF5B626B : 0xFF484E57, k++, warm, fog), line);
            }
            for (int c = 0; c < 6; c++) {
                double x = -w + w * c / 3, z = x + w / 3;
                quad(x, hh, a, z, hh, a, z, hh, b, x, hh, b, tone((c + i) % 2 == 1 ? 0xFF4A4640 : 0xFF57524A, k++, lit * .55, fog), line);
                quad(x, -hh, a, z, -hh, a, z, -hh, b, x, -hh, b, tone(0xFF2B2F36, k++, lit * .3, fog), line);
            }
        }
        // End wall with a barred gate
        double fw = w / ds[n], fh = hh / ds[n];
        for (int r = 0; r < 8; r++) for (int c = 0; c < 9; c++) {
            double bw = fw / 4, x0 = Math.max(-fw, -fw + bw * (c - r % 2 * .5)), x1 = Math.min(fw, -fw + bw * (c + 1 - r % 2 * .5));
            if (x1 <= x0) continue;
            h.rect(x0, -fh + fh * r / 4, x1 - x0, fh / 4, 0xFF090A0C);
            h.rect(x0 + fw * .008, -fh + fh * r / 4 + fw * .008, x1 - x0 - fw * .016, fh / 4 - fw * .016, mix(mix(0xFF4A5058, BLACK, rnd(k++) * .3), 0xFFC9752C, .1 + .12 * (1 - Math.abs(c - 4) / 4.0)));
        }
        h.rect(-fw * .42, -fh * .5, fw * .84, fh * 1.5, 0xFF2B2F35);
        h.rect(-fw * .34, -fh * .38, fw * .68, fh * 1.38, 0xFF15100D);
        for (int c = 0; c < 6; c++) h.rect(-fw * .31 + fw * .118 * c, -fh * .38, fw * .03, fh * 1.38, 0xFF5D4A36);
        for (int r = 0; r < 4; r++) h.rect(-fw * .34, -fh * .2 + fh * .32 * r, fw * .68, fh * .035, 0xFF4A3A2B);
        for (int i = 1; i < n; i += 3) for (int s = -1; s <= 1; s += 2) {
            double u = 1 / Math.sqrt(ds[i] * ds[i + 1]), x = s * w * .95 * u, y = -hh * .12 * u;
            glow(x, y, 120 * u, 0xFFFFAB4A, .5);
            h.rect(x - 4 * u, y, 8 * u, 38 * u, 0xFF6B4526);
            h.rect(x + u, y, 3 * u, 38 * u, 0xFF432A16);
            h.rect(x - 7 * u, y - 16 * u, 14 * u, 17 * u, 0xFFFF9A2E);
            h.rect(x - 4 * u, y - 11 * u, 8 * u, 11 * u, 0xFFFFE08A);
            h.rect(x - 3 * u, y - 24 * u, 6 * u, 8 * u, 0xFFFF7A1C);
        }
    }

    private static int tone(int c, int k, double warm, double fog) { return mix(mix(mix(c, BLACK, rnd(k) * .22), 0xFFC9752C, warm), 0xFF08090C, fog); }

    private static void room(double dim) {
        h.rect(0, 0, 480, 672, 0xFF08090C);
        AffineTransform old = h.g.getTransform();
        h.g.translate(240, 320);
        hall(330, 340, SHORT);
        h.g.setTransform(old);
        if (dim > 0) h.rect(0, 0, 480, 672, alpha(0xFF07090B, dim));
    }

    // ---- 15 player list ----

    private record P(String name, String cls, Integer level, String others, Integer hp, Integer far, String gear, char flag) { }
    private static P p(String n, String c, Integer l, String o, Integer hp, Integer d, String g, char f) { return new P(n, c, l, o, hp, d, g, f); }
    // flag: s yourself, t teammate, x eliminated, e health known only from the entity
    private static final List<P> PEOPLE = List.of(
            p("Ashwick", "Knight", 42, "Hun 34, Sha 12", 18, 0, "222232", 's'), p("Verdane", "Hunter", 38, "Asn 21", 14, 9, "223222", 't'), p("Tollan", "Shaman", 31, "Kni 18, Asn 7", 20, 16, "122231", 't'),
            p("Moss_Knight", "Knight", 47, "Sha 22", 11, 24, "333233", 'n'), p("Brindlow", "Sorcerer", 45, "Hun 30", 20, 41, "33222-", 'e'), p("Quillan", "Assassin", 44, "Kni 25", null, null, "32223-", 'x'),
            p("Hexabel", "Sorcerer", 40, "Sha 33", 16, null, "23323-", 'n'), p("Oakhelm", "Warrior", 39, "Asn 11", 7, 33, "323232", 'n'), p("Fennrick", "Hunter", 37, "Kni 20", 20, null, "22323-", 'n'),
            p("Saltmere", "Shaman", 36, "Hun 14", 13, 58, "132221", 'e'), p("Duskpetal", "Assassin", 35, "Hun 29", 19, 47, "21133-", 'n'), p("Grimlow", "Knight", 33, "Sor 9", null, null, "222122", 'x'),
            p("Ivoryn", "Sorcerer", 32, "War 16", 5, 28, "12213-", 'n'), p("Cobbleton", "Warrior", 29, "Hun 8", 20, null, "112212", 'n'), p("Wrenfield", "Hunter", 28, "Sha 19", 17, 62, "11122-", 'n'),
            p("Nettle_Fox", "Assassin", 26, "Kni 13", 12, 37, "11122-", 'e'), p("Pyrewood", "Sorcerer", 24, "Kni 6", null, null, "11112-", 'x'), p("Larkspur", "Shaman", 21, "Asn 10", 20, null, "111111", 'n'),
            p("Tinderfoot", "Hunter", 17, "Kni 5", 9, 51, "11111-", 'n'), p("Rookwell", "Knight", 13, "", null, null, "111111", 'x'), p("Emberlin", "Assassin", 8, "", 15, 70, "1-111-", 'n'));
    private static final String[] SLOTS = {"HEAD", "CHEST", "LEGS", "FEET", "MAINHAND", "OFFHAND"}, SLOT_TITLES = {"Helmet", "Chestplate", "Leggings", "Boots", "Main hand", "Off hand"};
    private static final double[][][] SLOT_SHAPES = {{{2, 2, 10, 2, 10, 9, 8, 9, 8, 6, 4, 6, 4, 9, 2, 9}}, {{1, 2, 4, 2, 4, 3, 8, 3, 8, 2, 11, 2, 11, 6, 9, 6, 9, 11, 3, 11, 3, 6, 1, 6}},
            {{3, 1, 9, 1, 9, 11, 7, 11, 7, 6, 5, 6, 5, 11, 3, 11}}, {{2, 2, 5, 2, 5, 9, 1, 9, 1, 7, 2, 7}, {7, 2, 10, 2, 10, 7, 11, 7, 11, 9, 7, 9}},
            {{9, 1, 11, 1, 11, 3, 6, 8, 4, 6}, {2, 6, 6, 10, 5, 11, 3.5, 9.5, 2, 11, 1, 10, 2.5, 8.5, 1, 7}}, {{2, 2, 10, 2, 10, 7, 6, 11, 2, 7}}};
    private static final Map<String, double[][]> CLASS_SHAPES = Map.of(
            "Knight", new double[][]{{2, 2, 10, 2, 10, 7, 6, 11, 2, 7}}, "Hunter", new double[][]{{3, 1, 5, 1, 9, 5, 9, 7, 5, 11, 3, 11, 6, 7, 6, 5}, {1, 5.4, 11, 5.4, 11, 6.6, 1, 6.6}},
            "Sorcerer", new double[][]{{5, 1, 7, 1, 7, 4, 10, 5, 10, 7, 7, 8, 7, 11, 5, 11, 5, 8, 2, 7, 2, 5, 5, 4}}, "Shaman", new double[][]{{3, 1, 9, 1, 9, 4, 8, 4, 8, 6, 10, 6, 10, 9, 8, 9, 8, 11, 4, 11, 4, 9, 2, 9, 2, 6, 4, 6, 4, 4, 3, 4}},
            "Assassin", SLOT_SHAPES[4], "Warrior", new double[][]{{5, 1, 7, 1, 7, 11, 5, 11}, {7, 1, 11, 2, 11, 6, 7, 7}, {5, 1, 1, 2, 1, 6, 5, 7}});

    private static void shape(double[][] parts, double x, double y, double size, int c) {
        AffineTransform old = h.g.getTransform();
        h.g.translate(x, y);
        h.g.scale(size / 12, size / 12);
        for (double[] part : parts) h.poly(c, part);
        h.g.setTransform(old);
    }

    private static boolean mate(P p) { return p.flag == 't' && Roster.cfg.teamDetection; }
    private static Integer hp(P p) { return p.flag == 'e' && !Roster.cfg.entityHealth ? null : p.hp; }

    private static int classColor(String name) {
        for (ClassDef c : Roster.cfg.classes) if (name.equalsIgnoreCase(c.name)) return c.argb();
        return WHITE;
    }

    /** One column: its row title, width and heading. */
    private record Col(String title, double w, String head) { }

    private static void roster() {
        HudConfig c = Roster.cfg;
        room(.5);
        if (!Extras.graphics || !c.enabled) {
            h.rect(60, 190, 360, 150, 0x990B0D10);
            dashed(60, 190, 360, 150, 0xA0AEB8B4);
            h.center("Player list is off", 240, 240, 20, true, 0xFFE3E9E6);
            h.center(!Extras.graphics ? "NIC graphics are off" : Prefs.rosterKey != 0 ? "Turn it on here, or press " + key(Prefs.rosterKey) + " in game" : "Turn it on to see your match", 240, 272, 14, false, 0xFFC2CBC7);
            hot.add("Player roster", 60, 190, 360, 150);
        } else list(c);

        // What the list does around it
        String[] heads = {"Where it sits", "Holding Tab", "After you die"};
        for (int i = 0; i < 3; i++) {
            double x = 20 + i * 149;
            box(x, 548, 142, 108, 0xF011161A, EDGE);
            h.text(heads[i], x + 10, 555, 13, true, WHITE);
            h.rect(x + 10, 576, 122, 54, 0xFF252C33);
            h.rect(x + 10, 612, 122, 18, 0xFF343B40);
        }
        boolean shown = c.enabled && Extras.graphics;
        double sw = Math.min(100, 46 * c.scale / .7), sh = Math.min(50, 30 * c.scale / .7);
        double sx = 30 + Math.clamp(c.posX * 122, 0, 122 - sw), sy = 576 + Math.clamp(c.posY * 54, 0, 54 - sh);
        if (shown) box(sx, sy, sw, sh, alpha(accent, .35), accent);
        h.text("Size " + Math.round(c.scale * 100) + "%", 30, 635, 12, false, DIM);
        hot.add("Preview & position", 20, 548, 142, 108);

        // The normal player list, with levels if wanted
        h.rect(205, 580, 70, 30, 0xE0101418);
        String[] tab = {"Verdane", "Tollan"};
        int[] level = {38, 31};
        for (int i = 0; i < 2; i++) {
            double x = 208;
            if (c.tabLevels) {
                h.text("[Lv " + level[i] + "]", x, 582 + i * 13, 10, false, 0xFFFFCD62);
                x += 33;
            }
            h.text(Hd.fit(tab[i], 274 - x, 10, false), x, 582 + i * 13, 10, false, WHITE);
        }
        if (shown && !c.hideWithTab) box(279, 578, 20, 34, alpha(accent, .35), accent);
        h.text(c.hideWithTab ? "Our list hides" : "Our list stays", 179, 635, 12, false, DIM);
        hot.add("Tab levels", 200, 576, 78, 40);
        hot.add("Hide with Tab", 169, 616, 142, 40);

        h.rect(328, 576, 122, 54, 0x55901818);
        h.center("You died", 373, 594, 13, true, 0xFFFFB0A8);
        if (shown && Extras.rosterStay) box(412, 578, 35, 36, alpha(accent, .35), accent);
        h.text(Extras.rosterStay ? "Our list stays" : "Our list closes", 328, 635, 12, false, DIM);
        hot.add("Keep list visible", 318, 548, 142, 108);
    }

    private static void list(HudConfig c) {
        List<P> all = new ArrayList<>(PEOPLE);
        if (!c.hideFakeTabEntries) all.add(p("~tab_slot_04", "", null, "", null, null, "------", 'n'));
        all.removeIf(p -> p.flag == 's' ? !c.showSelf : c.teamOnly && !mate(p) || !c.teamOnly && !c.showTeammates && mate(p) || !c.showEliminated && p.flag == 'x' || c.nearbyOnly && p.far == null);
        Comparator<P> by = switch (c.sortMode) {
            case LEVEL -> Comparator.comparingInt((P p) -> p.level == null ? 0 : -p.level);
            case NAME -> Comparator.comparing((P p) -> p.name.toLowerCase());
            case DISTANCE -> Comparator.comparingInt((P p) -> p.far == null ? 999 : p.far);
            case HEALTH -> Comparator.comparingInt((P p) -> hp(p) == null ? 0 : -hp(p));
            case CLASS -> Comparator.comparing((P p) -> p.cls.isEmpty() ? "~" : p.cls);
        };
        if (c.teammatesFirst) by = Comparator.comparingInt((P p) -> p.flag == 's' || mate(p) ? 0 : 1).thenComparing(by);
        if (c.eliminatedLast) by = Comparator.comparingInt((P p) -> p.flag == 'x' ? 1 : 0).thenComparing(by);
        all.sort(by);
        List<P> rows = all.subList(0, Math.min(all.size(), c.maxRows));
        List<Integer> slots = new ArrayList<>();
        if (c.showGear) for (int i = 0; i < 6; i++) if (c.gearSlots.contains(SLOTS[i])) slots.add(i);

        double tight = c.compact ? .84 : 1, cell = (c.compact ? 11.5 : 13) + 1.5;
        List<Col> cols = new ArrayList<>();
        if (c.showIcons) cols.add(new Col("Class icons", 19 * tight, ""));
        cols.add(new Col("Players & sorting", 86 * tight, "Player"));
        if (c.showClass) cols.add(new Col("Class name", 60 * tight, "Class"));
        if (c.showLevel) cols.add(new Col("Level", 27 * tight, "Lvl"));
        if (Extras.rosterClasses) cols.add(new Col("Other class levels", 88 * tight, "Other levels"));
        if (c.showHp) cols.add(new Col("Player health", 34 * tight, "HP"));
        if (c.showDist) cols.add(new Col("Distance", 40 * tight, "Dist"));
        if (!slots.isEmpty()) cols.add(new Col("Equipment", slots.size() * cell, "Gear"));
        double row = c.compact ? 18 : 22, w = Math.max(150, cols.stream().mapToDouble(Col::w).sum() + 14), hh = 48 + Math.max(1, rows.size()) * row + 6;
        // The list is small in game, so it is shown larger here. Auto fit is the game's own rule
        double s = c.scale * 1.35;
        if (c.autoFit) s = Math.min(s, Math.min(448 / w, 516 / hh));
        double left = Math.max(16, 240 - w * s / 2), top = Math.max(14, 274 - hh * s / 2);

        Shape clip = h.g.getClip();
        AffineTransform old = h.g.getTransform();
        h.g.clip(new Rectangle2D.Double(0, 0, 480, 540));
        h.g.translate(left, top);
        h.g.scale(s, s);
        double op = c.backgroundOpacity / 100.0;
        h.rect(0, 0, w, hh, alpha(Prefs.theme == 4 ? 0xFF09221D : 0xFF101420, op));
        h.frame(0, 0, w, hh, 1, alpha(accent, .2 + op * .5));
        h.text("Players", 7, 6, 15, true, accent);
        String count = rows.stream().filter(p -> p.flag != 'x').count() + " alive";
        if (rows.size() < all.size()) count = rows.size() + " of " + all.size();
        h.right(count, w - 7, 8, 12, false, 0xFFC9D1CD);
        h.rect(6, 27, w - 12, 1, 0x60FFFFFF);
        for (int i = 0; i < rows.size(); i++) {
            P p = rows.get(i);
            double y = 48 + i * row;
            int mark = p.flag == 's' ? accent : mate(p) ? HudRenderer.TEAMMATE : 0;
            if (mark != 0) {
                h.rect(1, y, w - 2, row, alpha(mark, .06 + op * .12));
                h.rect(0, y, 3, row - 1, mark);
            } else if (i % 2 == 0) h.rect(1, y, w - 2, row, alpha(WHITE, op * .06));
        }
        if (rows.isEmpty()) h.center("No players match", w / 2, 51, 12, false, 0xFFD5DCD9);
        String sorted = switch (c.sortMode) { case LEVEL -> "Lvl"; case NAME -> "Player"; case DISTANCE -> "Dist"; case HEALTH -> "HP"; case CLASS -> "Class"; };
        double x = 8, size = c.compact ? 11 : 12.5;
        for (Col col : cols) {
            boolean on = col.head.equals(sorted);
            h.text(Hd.fit(col.head, col.w, 11, on), x, 31, 11, on, on ? accent : 0xFFA9B4AF);
            if (on) h.rect(x, 44, Math.min(col.w - 4, Hd.width(col.head, 11, true)), 1.5, accent);
            for (int i = 0; i < rows.size(); i++) cell(c, rows.get(i), col, x, 48 + i * row, row, size, slots, cell);
            if (left + x * s < 470) hot.add(on ? "Sort by" : col.title, left + x * s, top + 28 * s, col.w * s, Math.max(20, Math.min(520, (hh - 28) * s)));
            x += col.w;
        }
        h.g.setTransform(old);
        h.g.setClip(clip);
        hot.add("Player roster", left, top, 90 * s, 27 * s);
        if (left + (w - 80) * s < 470) hot.add("Row limit", left + (w - 80) * s, top, 80 * s, 27 * s);
    }

    private static void cell(HudConfig c, P p, Col col, double x, double y, double row, double size, List<Integer> slots, double step) {
        boolean out = p.flag == 'x';
        double ty = y + (row - size * 1.25) / 2;
        int plain = out ? 0xFF8B9290 : 0xFFE6EBE9;
        switch (col.title) {
            case "Class icons" -> {
                if (!p.cls.isEmpty()) shape(CLASS_SHAPES.get(p.cls), x, y + (row - col.w * .74) / 2, col.w * .74, out ? 0xFF6A6A6A : classColor(p.cls));
            }
            case "Players & sorting" -> {
                String name = Hd.fit(p.name, col.w - 4, size, p.flag == 's');
                h.text(name, x, ty, size, p.flag == 's', out ? 0xFF8B9290 : p.flag == 's' ? accent : mate(p) ? HudRenderer.TEAMMATE : 0xFFF0F0F0);
                if (out) h.rect(x - 1, y + row / 2, Hd.width(name, size, false) + 2, 1.2, 0xFFD05050);
            }
            case "Class name" -> h.text(p.cls.isEmpty() ? "-" : p.cls, x, ty, size, false, out || p.cls.isEmpty() ? 0xFF8B9290 : classColor(p.cls));
            case "Level" -> h.text(p.level == null ? "-" : "" + p.level, x, ty, size, false, out ? plain : HudRenderer.LEVEL);
            case "Other class levels" -> h.text(Hd.fit(p.others, col.w - 3, size - 1.5, false), x, ty + .8, size - 1.5, false, out ? 0xFF7F8684 : 0xFFB4BEBA);
            case "Distance" -> h.text(p.far == null ? "-" : p.far + " m", x, ty, size, false, plain);
            case "Player health" -> {
                Integer v = hp(p);
                int color = v == null ? 0xFF8B9290 : v > 12 ? 0xFF6FE06F : v > 6 ? 0xFFF2C14B : 0xFFFF6A5E;
                h.text(v == null ? "-" : "" + v, x, ty - (v == null ? 0 : 1.5), size, false, color);
                if (v != null) {
                    h.rect(x, y + row - 4, col.w - 10, 2, 0xFF30363A);
                    h.rect(x, y + row - 4, (col.w - 10) * v / 20, 2, color);
                }
            }
            default -> {
                for (int k = 0; k < slots.size(); k++) {
                    char r = p.gear.charAt(slots.get(k));
                    boolean cached = p.far == null, has = r != '-' && (!cached || c.keepLastSeenGear);
                    double gx = x + k * step, g = step - 1.5, gy = y + (row - g) / 2 - .8;
                    int color = !c.rarityBackgrounds ? 0xFFC3CBC8 : r == '3' ? RARE : r == '2' ? 0xFF30AC35 : 0xFFA8A8A8;
                    h.rect(gx, gy, g, g, has ? alpha(color, .3) : 0x40000000);
                    h.frame(gx, gy, g, g, .8, has ? alpha(color, cached ? .55 : .9) : 0x605A6468);
                    if (has) shape(SLOT_SHAPES[slots.get(k)], gx + g * .1, gy + g * .1, g * .8, alpha(c.rarityBackgrounds ? mix(color, WHITE, .45) : WHITE, cached ? .7 : 1));
                    if (has && cached && c.showGearAge) h.rect(gx, gy + g, g, 1.6, 0xFFFFBF46);
                }
            }
        }
    }

    // ---- 18 health bars ----

    private static void bars() {
        room(0);
        man(330, 432, 4.6, 4.6, GOBLIN, false);
        man(150, 460, 6, 6, BLUE, false);
        boolean over = !Extras.hidden(Extras.killHp);

        // Boss bar
        if (Extras.graphics && Extras.gildedBoss) {
            int[] molten = {0xFF7A4508, 0xFF9C5E0E, 0xFFC07A16, 0xFFDD9A25, 0xFFF3BE45, 0xFFFFE08A, 0xFFB97718};
            h.rect(60, 52, 360, 26, 0xFF1A0F03);
            h.rect(60, 54, 360, 2, 0xFFF0C04A);
            h.rect(60, 74, 360, 2, 0xFFB87A1C);
            h.rect(60, 58, 360, 14, 0xFF2B1A07);
            for (int i = 0; i < 7; i++) h.rect(60, 58 + i * 2, 238, 2, molten[i]);
            h.rect(296, 58, 2, 14, 0xFFFFF6D2);
            for (int i = 1; i < 10; i++) if (i != 5) h.rect(60 + i * 36, 66, 1.5, 6, i * 36 < 238 ? 0xFF5A3206 : 0xFFC9962F);
            for (int x : new int[]{60, 420}) {
                h.poly(0xFF1A0F03, x - 23, 65, x, 42, x + 23, 65, x, 88);
                h.poly(0xFFF0C04A, x - 19, 65, x, 46, x + 19, 65, x, 84);
                h.poly(0xFFB87A1C, x - 19, 65, x + 19, 65, x, 84);
                h.poly(0xFF1A0F03, x - 10, 65, x, 55, x + 10, 65, x, 75);
                h.poly(0xFFB3202C, x - 7, 65, x, 58, x + 7, 65, x, 72);
            }
            h.poly(0xFF1A0F03, 214, 50, 226, 57, 240, 44, 254, 57, 266, 50, 261, 82, 240, 92, 219, 82);
            h.poly(0xFFF0C04A, 218, 56, 227, 62, 240, 49, 253, 62, 262, 56, 258, 79, 240, 87, 222, 79);
            h.poly(0xFFB87A1C, 222, 75, 258, 75, 258, 79, 240, 87, 222, 79);
            h.poly(0xFFB3202C, 240, 62, 247, 70, 240, 78, 233, 70);
            h.label("Goblin Chief", 240, 20, 17, true, 0xFFFFE08A);
        } else {
            h.label("Goblin Chief", 240, 34, 15, false, WHITE);
            h.rect(80, 56, 320, 12, 0xFF15080A);
            h.rect(82, 58, 316, 8, 0xFF4A1518);
            h.rect(82, 58, 209, 8, 0xFFD42F38);
        }
        hot.add("Gilded boss bar", 36, 16, 408, 78);

        // Over heads
        h.label("Moss_Knight", 150, 206, 14, true, WHITE);
        if (over && Extras.playerHp) over(150, 260, 14, 20, 0xFF45D25A);
        hot.add("HP above players", 80, 200, 140, 62);
        h.label("Goblin", 330, 230, 14, true, WHITE);
        if (over && Extras.mobHp) over(330, 281, 9, 20, 0xFFF0A02C);
        hot.add("HP above mobs", 264, 224, 132, 60);
        if (Extras.graphics && Extras.killed && Extras.killHp) h.label("Killswitch: HP bars off", 240, 300, 14, true, RED);

        target();

        // Hotbar with health and stamina
        boolean nic = Extras.graphics && Prefs.align;
        double left = 80, slot = 35.5;
        if (nic) {
            int[][] look = {{0xFF542434, 0xFFB52E46, 0xFFFF7581}, {0xFF153E30, 0xFF28874C, 0xFF8EE493}};
            for (int i = 0; i < 2; i++) {
                h.rect(left, 560 + i * 24, 320, 20, 0xFF191522);
                h.rect(left + 2, 562 + i * 24, 316, 16, look[i][0]);
                h.rect(left + 3, 563 + i * 24, i == 0 ? 251 : 204, 14, look[i][1]);
                h.rect(left + 3, 563 + i * 24, i == 0 ? 251 : 204, 2.5, look[i][2]);
            }
            h.rect(left, 608, 320, 40, 0xE0181623);
            h.frame(left, 608, 320, 40, 1.5, 0xFF5E596B);
            for (int i = 1; i < 9; i++) h.rect(left + i * slot, 611, 1.5, 34, 0xA0211F30);
            for (double x : new double[]{left, left + 320}) for (int y = 548; y < 658; y += 8) h.rect(x - .75, y, 1.5, 5, accent);
        } else {
            for (int i = 0; i < 10; i++) {
                heart(56 + i * 17, 578, i < 8);
                h.poly(0xFF171204, 253 + i * 17, 573, 264 + i * 17, 573, 260 + i * 17, 579, 266 + i * 17, 579, 254 + i * 17, 592, 257 + i * 17, 583, 251 + i * 17, 583);
                h.poly(i > 2 ? 0xFFF2C230 : 0xFF3A3014, 254.5 + i * 17, 574.5, 261 + i * 17, 574.5, 257.5 + i * 17, 580.5, 262.5 + i * 17, 580.5, 257 + i * 17, 587, 258.5 + i * 17, 581.8, 253 + i * 17, 581.8);
            }
            for (int i = 0; i < 9; i++) {
                h.rect(left + i * slot, 608, slot, 40, 0xFF08080B);
                h.rect(left + i * slot + 1.5, 609.5, slot - 3, 37, 0xFF5B5C64);
                h.rect(left + i * slot + 4, 612, slot - 8, 32, 0xFF2B2C34);
            }
        }
        h.frame(left - 1, 607, slot + 2, 42, 2.5, WHITE);
        shape(SLOT_SHAPES[4], left + 6, 617, 23, 0xFFDDE5EB);
        h.rect(left + slot + 11, 621, 14, 18, 0xFFE0405A);
        h.rect(left + slot + 14, 615, 8, 7, 0xFFBFD4E0);
        shape(CLASS_SHAPES.get("Hunter"), left + 2 * slot + 7, 617, 22, 0xFFC98A3A);
        hot.add("Align hotbar and bars", 50, 556, 380, 96);
        if (!Extras.graphics) {
            h.rect(156, 524, 168, 24, 0xE00B0E11);
            h.center("NIC graphics are off", 240, 529, 13, false, 0xFFD5DBE0);
        }
    }

    private static void over(double x, double y, int hp, int max, int color) {
        if (Extras.hpText) heartText(hp + "", x, y - 32, color);
        if (!Extras.hpBar) return;
        h.rect(x - 42, y - 10, 84, 12, 0xFF0B0B0B);
        h.rect(x - 40, y - 8, 80, 8, 0xFF2A2A2E);
        h.rect(x - 40, y - 8, 80.0 * hp / max, 8, color);
        h.rect(x - 40, y - 8, 80.0 * hp / max, 2.5, 0x55FFFFFF);
    }

    private static void heartText(String s, double x, double y, int color) {
        h.label(s, x - 8, y, 15, true, color);
        heart(x + 4, y + 2, true);
    }

    private static void heart(double x, double y, boolean on) {
        h.poly(0xFF14080A, x + 1, y - 1, x + 6, y - 1, x + 7.5, y + 1, x + 9, y - 1, x + 14, y - 1, x + 16, y + 2, x + 16, y + 6, x + 7.5, y + 15, x - 1, y + 6, x - 1, y + 2);
        h.poly(on ? 0xFFE8323C : 0xFF3A1B20, x + 2, y + 1, x + 5, y + 1, x + 7.5, y + 3.5, x + 10, y + 1, x + 13, y + 1, x + 14.5, y + 3, x + 14.5, y + 5.5, x + 7.5, y + 13, x + .5, y + 5.5, x + .5, y + 3);
        if (on) h.rect(x + 2.5, y + 2.5, 2.5, 2.5, 0xFFFFB3B3);
    }

    /** The target health panel, with its own settings. Not loaded yet means its defaults. */
    private static void target() {
        dev.targethealth.client.config.HudConfig c = null;
        try { c = dev.targethealth.client.TargetHealthFeature.config(); } catch (LinkageError | RuntimeException e) { } // the preview still works without it
        if (c == null) c = new dev.targethealth.client.config.HudConfig();
        hot.add("Target health", 130, 468, 220, 48);
        if (!Extras.graphics) return;
        if (!c.enabled) {
            dashed(150, 480, 180, 30, 0xA0D5DBE0);
            h.center("Target health is off", 240, 487, 13, false, 0xFFD5DBE0);
            return;
        }
        double s = Math.clamp(c.scalePercent / 100.0, .5, 1.3);
        AffineTransform old = h.g.getTransform();
        Composite was = see(Math.clamp(c.opacityPercent / 100.0, .05, 1));
        h.g.translate(240 + c.offsetX * .3, 482 + (c.offsetY - 18) * .15);
        h.g.scale(s, s);
        int bar = BLACK | c.highColor, numbers = c.numbersMatchBar ? bar : BLACK | c.numberColor;
        String text = "14 / 20";
        if (c.showName) h.label("Moss_Knight", c.showNumbers && !c.numbersOnBar ? -46 : 0, -16, 15, true, BLACK | c.nameColor);
        if (c.showNumbers && !c.numbersOnBar) h.label(text, c.showName ? 62 : 0, -16, 15, true, numbers);
        if (c.showBar) {
            h.rect(-102, 4, 204, 18, BLACK | c.frameColor);
            h.rect(-100, 6, 200, 14, BLACK | c.emptyColor);
            h.rect(-100, 6, 140, 14, bar);
            h.rect(-100, 6, 140, 4, 0x4DFFFFFF);
            if (LastHit.enabled) h.rect(40, 6, 36, 14, 0xFFFFD9A0);
        }
        if (c.showNumbers && c.numbersOnBar) h.label(text, 0, 5, 13, true, c.numbersMatchBar ? WHITE : numbers);
        if (LastHit.enabled) h.label("-3.6 last hit", 58, 25, 14, true, 0xFFFF7B70);
        h.g.setComposite(was);
        h.g.setTransform(old);
        hot.add("Last hit damage", 240, 506, 120, 24);
    }

    // ---- 19 killswitch ----

    private static void kill() {
        boolean on = Extras.killed;
        String[] titles = {"Kills ESP", "Kills tracers", "Kills rare tracker", "Kills boss markers", "Kills HP bars", "Kills arena alerts", "Kills smart loot", "Kills block when attacked", "Kills auto clicker", "Kills triggerbot"};
        String[] names = {"ESP", "Tracers", "Rare tracker", "Boss markers", "HP bars", "Arena alerts", "Smart loot", "Block", "Auto clicker", "Triggerbot"};
        boolean[] cut = {Extras.killEsp, Extras.killTracers, Extras.killRare, Extras.killMarkers, Extras.killHp, Extras.killArena, Extras.killLoot, Extras.killBlock, Extras.killClicker, Extras.killTrigger};
        int covered = 0;
        for (boolean b : cut) if (b) covered++;
        h.rect(0, 0, 480, 672, BG);
        if (on) glow(240, 60, 300, accent, .35);
        box(20, 20, 440, 80, on ? accent : 0xFF1A2026, on ? mix(accent, WHITE, .5) : EDGE);
        // Power switch
        box(36, 40, 72, 40, on ? onAccent : 0xFF0C0F12, on ? onAccent : 0xFF59636B);
        h.rect(on ? 74 : 40, 44, 30, 32, on ? accent : 0xFF7D8790);
        h.text(on ? "Killswitch ON" : "Killswitch ready", 126, 34, 22, true, on ? onAccent : WHITE);
        h.text(on ? covered + " of 10 groups are off now" : covered + " of 10 groups turn off", 126, 66, 14, false, on ? onAccent : DIM);
        String k = Extras.killKey == 0 ? "No key" : key(Extras.killKey);
        double kw = Math.max(38, Hd.width(k, 17, true) + 20);
        h.rect(444 - kw, 40, kw, 40, on ? onAccent : 0xFF59636B);
        h.rect(446 - kw, 41, kw - 4, 34, on ? mix(onAccent, accent, .25) : 0xFF2A3138);
        h.center(k, 444 - kw / 2, 47, 17, true, WHITE);
        hot.add("Killswitch", 20, 20, 412 - kw, 80);
        hot.add("Killswitch key", 444 - kw, 40, kw, 40);

        for (int i = 0; i < 10; i++) {
            double x = 20 + i % 2 * 224, y = 114 + i / 2 * 109;
            boolean gone = on && cut[i];
            box(x, y, 216, 101, gone ? 0xFF101316 : BOX, gone ? 0xFF2A3036 : on ? mix(accent, BG, .45) : EDGE);
            h.rect(x + 8, y + 8, 84, 85, gone ? 0xFF0B0D10 : 0xFF252C33);
            Composite was = see(gone ? .25 : 1);
            AffineTransform old = h.g.getTransform();
            h.g.translate(x + 50, y + 50);
            icon(i);
            h.g.setTransform(old);
            h.g.setComposite(was);
            if (cut[i]) {
                path(8, 0xC0000000, x + 14, y + 87, x + 86, y + 14);
                path(4, RED, x + 14, y + 87, x + 86, y + 14);
            }
            h.text(names[i], x + 102, y + 26, 16, true, gone ? 0xFF8B949C : WHITE);
            String state = gone ? "Off now" : cut[i] ? "Turns off" : on ? "Still running" : "Stays on";
            h.text(state, x + 102, y + 52, 14, false, cut[i] ? 0xFFFF8C7A : 0xFF8FDDA0);
            hot.add(titles[i], x, y, 216, 101);
        }
    }

    /** Picture of a killswitch group, about 60 x 60 around 0, 0. */
    private static void icon(int i) {
        switch (i) {
            case 0 -> {
                h.rect(-19, -35, 38, 70, alpha(0xFF24FF44, .18));
                man(0, 32, 2, 2, RED_MAN, false);
                h.stroke(Hd.path(true, -10, -34, 10, -34, 10, -18, 18, -18, 18, 8, 9, 8, 9, 34, -9, 34, -9, 8, -18, 8, -18, -18, -10, -18), 2.5, 0xFF24FF44);
            }
            case 1 -> {
                int[][] to = {{-30, -26, 0xFFFF5A50}, {30, -20, 0xFFFFBF46}, {-24, 28, 0xFFFF7AF0}, {28, 30, 0xFFA060FF}};
                for (int[] t : to) {
                    h.line(0, 0, t[0], t[1], 2.5, t[2]);
                    h.rect(t[0] - 4, t[1] - 4, 8, 8, t[2]);
                }
                h.rect(-8, -1.5, 16, 3, WHITE);
                h.rect(-1.5, -8, 3, 16, WHITE);
            }
            case 2 -> {
                chest(0, 14, true);
                h.poly(0xFF0B0D10, 0, -36, 13, -23, 0, -10, -13, -23);
                h.poly(0xFFFF7AF0, 0, -32, 9, -23, 0, -14, -9, -23);
            }
            case 3 -> {
                h.poly(0xFF0B0D10, -22, -32, 22, -32, 22, 10, 0, 34, -22, 10);
                h.poly(0xFFA060FF, -18, -28, 18, -28, 18, 8, 0, 28, -18, 8);
                h.rect(-11, -14, 8, 8, WHITE);
                h.rect(3, -14, 8, 8, WHITE);
                h.rect(-7, 1, 14, 4, 0xFF2A1450);
            }
            case 4 -> {
                heartText("14", 0, -24, 0xFF45D25A);
                h.rect(-34, 4, 68, 14, 0xFF0B0B0B);
                h.rect(-32, 6, 64, 10, 0xFF3A1519);
                h.rect(-32, 6, 45, 10, 0xFF45D25A);
                h.rect(-32, 6, 45, 3, 0x55FFFFFF);
            }
            case 5 -> {
                box(-35, -20, 70, 40, 0xFF5C0F16, 0xFFFF5252);
                h.center("Ambush", 0, -9, 15, true, WHITE);
            }
            case 6 -> {
                chest(0, 8, false);
                h.poly(0xFF0B0D10, -11, -34, 11, -34, 11, -26, 17, -26, 0, -9, -17, -26, -11, -26);
                h.poly(0xFFFFBF46, -8, -31, 8, -31, 8, -23, 11, -23, 0, -13, -11, -23, -8, -23);
            }
            case 7 -> {
                h.poly(0xFFAAB4BE, -24, -30, 24, -30, 24, 8, 0, 34, -24, 8);
                h.poly(0xFF8A5527, -19, -25, 19, -25, 19, 6, 0, 27, -19, 6);
                h.poly(0xFF6C401B, 0, -25, 19, -25, 19, 6, 0, 27);
                h.rect(-3, -25, 6, 50, 0xFFAAB4BE);
                h.rect(-19, -8, 38, 6, 0xFFAAB4BE);
            }
            case 8 -> {
                h.rect(-20, -30, 40, 62, 0xFF0B0D10);
                h.rect(-17, -27, 34, 56, 0xFFD5DBE1);
                h.rect(-17, -27, 16, 22, accent);
                h.rect(-1, -27, 2, 22, 0xFF0B0D10);
                h.rect(-17, -5, 34, 2, 0xFF0B0D10);
                path(2.5, WHITE, -24, -24, -32, -30);
                path(2.5, WHITE, -24, -14, -34, -14);
            }
            default -> {
                for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) path(4, 0xFFFFE14D, a * 28, b * 14, a * 28, b * 28, a * 14, b * 28);
                h.rect(-10, -1.5, 20, 3, WHITE);
                h.rect(-1.5, -10, 3, 20, WHITE);
            }
        }
    }

    private static void chest(double x, double y, boolean mimic) {
        h.rect(x - 27, y - 20, 54, 42, 0xFF20140B);
        h.rect(x - 24, y - 17, 48, 14, 0xFFA56A34);
        h.rect(x - 24, y - 17, 48, 3, 0xFFCF8F50);
        h.rect(x - 24, y, 48, 19, 0xFF8A5527);
        h.rect(x + 14, y - 17, 10, 36, 0x38000000);
        if (!mimic) { h.rect(x - 4, y - 7, 8, 12, 0xFFD5DBE1); return; }
        h.rect(x - 22, y - 5, 44, 7, 0xFF5C0F16);
        for (int i = 0; i < 5; i++) h.rect(x - 20 + i * 9, y - 5, 5, 4, WHITE);
        h.rect(x - 14, y - 13, 7, 5, 0xFFFF4040);
        h.rect(x + 7, y - 13, 7, 5, 0xFFFF4040);
    }

    // ---- 2 HUD ----

    private static void hud() {
        room(0);
        h.rect(231, 335, 18, 2, WHITE);
        h.rect(239, 327, 2, 18, WHITE);
        for (int i = 0; i < 9; i++) {
            h.rect(96 + i * 32, 600, 32, 32, 0xD00D1013);
            h.frame(96 + i * 32, 600, 32, 32, i == 0 ? 2.5 : 1, i == 0 ? WHITE : 0xFF59636A);
        }
        shape(SLOT_SHAPES[4], 101, 605, 22, 0xFFDDE5EB);
        h.rect(139, 610, 14, 16, 0xFFD84A3E);
        h.rect(143, 605, 6, 6, 0xFFC9D2D8);
        for (int i = 0; i < 10; i++) heart(97 + i * 16, 580, i < 8);

        String[] titles = {"Frame rate", "Coordinates", "Session timer", "Ping", "Server TPS"}, ids = {"fps", "coords", "timer", "ping", "tps"};
        long t = 760;
        try { t = Math.max(0, (System.nanoTime() - Client.start) / 1_000_000_000L); } catch (LinkageError e) { } // sample time
        String[] values = {"144 fps", "-112 / 71 / 304", t / 60 + ":" + (t % 60 < 10 ? "0" : "") + t % 60, "Ping 38 ms", "TPS 20.0"};
        boolean[] on = {Prefs.fps, Prefs.coords, Prefs.timer, Prefs.ping, Prefs.tps};
        int[] back = {0xEC211128, 0xEC0B2233, 0xEC191535, 0xEC0A2925, 0xF008241E}, ink = {0xFFFFEFFA, 0xFFE6FAFF, 0xFFF0ECFF, 0xFFE2FFF4, 0xFFFFF5DC};
        int theme = Math.floorMod(Prefs.theme, 5);
        Properties places = new Properties();
        Layout.save(places); // the only way to the dragged positions
        if (Boolean.parseBoolean(places.getProperty("hud.snap"))) {
            for (int x = 0; x < 480; x += 16) h.rect(x, 0, 1, 672, 0x1EFFFFFF);
            for (int y = 0; y < 672; y += 16) h.rect(0, y, 480, 1, 0x1EFFFFFF);
        }
        boolean master = Prefs.hud && Extras.graphics;
        for (int i = 0; i < 5; i++) {
            boolean xmas = theme == 4;
            double w = Hd.width(values[i], 16, false) + (xmas ? 50 : 26), hh = 32;
            double px = Double.parseDouble(places.getProperty("hud." + ids[i] + ".x")), py = Double.parseDouble(places.getProperty("hud." + ids[i] + ".y"));
            double x = px < 0 ? 16 : px * (480 - w), y = py < 0 ? 16 + i * 42 : py * (672 - hh);
            hot.add(titles[i], x, y, w, hh);
            if (!master || !on[i]) {
                h.rect(x, y, w, hh, 0x600B0E11);
                dashed(x, y, w, hh, 0x80D5DDD9);
                h.center(Hd.fit(titles[i], w - 8, 13, false), x + w / 2, y + 8, 13, false, 0xA0D5DDD9);
                continue;
            }
            h.rect(x, y, w, hh, back[theme]);
            if (xmas) {
                h.rect(x, y, 32, hh, 0xFF801D34);
                h.rect(x + 32, y, 2, hh, 0xFFFFCA65);
                h.rect(x + 34, y + hh - 2, w - 34, 2, 0xFFB98A47);
                h.poly(0xFF61DBA1, x + 16, y + 5, x + 26, y + 23, x + 6, y + 23);
                h.rect(x + 14, y + 23, 4, 4, 0xFFFFCA65);
                h.rect(x + 14.5, y + 3, 3, 4, 0xFFFFCA65);
            } else h.rect(x, y, 3.5, hh, accent);
            h.text(values[i], x + (xmas ? 42 : 14), y + 6.5, 16, false, ink[theme]);
        }
        if (Extras.graphics && !Prefs.hud) {
            h.rect(150, 380, 180, 32, 0xE00B0E11);
            h.center("Status bar is off", 240, 387, 15, true, WHITE);
        }
        hot.add("Status bar", 150, 380, 180, 32);
        if (!Extras.graphics) off();
    }

    // ---- 1 KastSize ----

    private static void kast() {
        var k = com.kast1ent.kastsize.KastSize.getConfig();
        var preset = k.getPresetEnum();
        boolean on = k.enabled, custom = k.useCustomAspect, steady = k.disableCameraShake;
        double want = custom ? k.customAspect : preset.getAspectRatio(), now = on ? want : 16 / 9.0, sx = 16 / 9.0 / now;
        String name = custom ? String.format(java.util.Locale.ROOT, "%.2f", want) : preset.getDisplayName();
        h.rect(0, 0, 480, 672, BG);
        Shape clip = h.g.getClip();
        h.g.clip(new Rectangle2D.Double(20, 28, 440, 260));
        h.rect(20, 28, 440, 260, 0xFF08090C);
        camera(0, 0, 0, 1, sx);
        if (!steady) {
            camera(-13, 7, -1.2, .28, sx);
            camera(12, -8, 1.2, .2, sx);
        }
        h.g.setPaint(new RadialGradientPaint(240, 158, 300, new float[]{.45f, 1}, new Color[]{new Color(0x00D01818, true), new Color(0x99D01818, true)}));
        h.g.fill(new Rectangle2D.Double(20, 28, 440, 260));
        h.rect(232, 157, 16, 2, WHITE);
        h.rect(239, 150, 2, 16, WHITE);
        if (k.showChatMessages) {
            String said = on ? "aspect set to " + name : "stretch is off";
            h.rect(20, 252, Hd.width("KastSize: " + said, 14, false) + 20, 26, 0xB8000000);
            h.text("KastSize:", 28, 256, 14, false, accent);
            h.text(said, 32 + Hd.width("KastSize:", 14, false), 256, 14, false, WHITE);
            hot.add("Chat feedback", 20, 252, 240, 26);
        }
        h.g.setClip(clip);
        if (!steady) {
            h.frame(11, 35, 440, 260, 1.5, 0x80FFFFFF);
            h.frame(30, 21, 440, 260, 1.5, 0x52FFFFFF);
        }
        h.frame(20, 28, 440, 260, 2.5, on ? accent : 0xFF5A636B);
        hot.add("Stretch view", 20, 28, 440, 222);
        h.text(on ? name : "16:9", 20, 308, 28, true, on ? accent : WHITE);
        h.text(on ? custom ? "custom ratio" : String.format(java.util.Locale.ROOT, "%.2f to 1", now) : "stretch is off", 30 + Hd.width(on ? name : "16:9", 28, true), 319, 15, false, DIM);
        h.right(steady ? "Steady when hit" : "Shakes when hit", 460, 319, 15, false, steady ? WHITE : 0xFFFF8C7A);
        hot.add("Disable camera shake", 320, 308, 140, 34);

        // Ratio ruler from 1 to 3
        h.rect(20, 392, 440, 7, 0xFF272D33);
        h.rect(20, 392, (want - 1) * 220, 7, on ? accent : 0xFF4A535B);
        var all = com.kast1ent.kastsize.AspectPreset.values();
        for (int i = 0; i < all.length; i++) {
            boolean pick = !custom && all[i] == preset;
            double x = 20 + (all[i].getAspectRatio() - 1) * 220;
            h.rect(x - 1, 385, 2, 20, pick ? WHITE : 0xFF717B84);
            h.center(all[i].getDisplayName(), x, i % 2 == 0 ? 364 : 408, 13, pick, pick ? WHITE : DIM);
        }
        double x = 20 + (want - 1) * 220;
        box(x - 7, 384, 14, 23, on ? accent : BG, on ? WHITE : 0xFFA5AEB6);
        h.text("1.00", 20, 408, 13, false, DIM);
        h.right("3.00", 460, 408, 13, false, DIM);
        h.text(custom ? "Slider ratio in use" : "Preset in use", 20, 436, 14, false, custom ? accent : 0xFFD5DBE0);
        hot.add("Aspect preset", 20, 360, 440, 22);
        hot.add("Aspect slider", 20, 383, 440, 44);
        hot.add("Custom ratio", 20, 430, 440, 26);

        // The same person before and after
        double[] at = {130, 350}, s = {1, sx};
        String[] says = {"Normal", !on ? "Not stretched" : sx > 1.01 ? "Wider" : sx < .99 ? "Narrower" : "Same as normal"};
        for (int i = 0; i < 2; i++) {
            int c = i == 1 && on ? accent : 0xFFC3CBD2;
            h.rect(at[i] - 90, 612, 180, 2, 0xFF39424A);
            man(at[i], 612, 4.3 * s[i], 4.3, RED_MAN, false);
            path(1.5, c, at[i] - 35 * s[i], 618, at[i] - 35 * s[i], 624, at[i] + 35 * s[i], 624, at[i] + 35 * s[i], 618);
            h.center(says[i], at[i], 632, 15, true, c);
        }
    }

    private static void camera(double dx, double dy, double turn, double a, double sx) {
        AffineTransform old = h.g.getTransform();
        Composite was = see(a);
        h.g.translate(240 + dx, 158 + dy);
        h.g.rotate(Math.toRadians(turn));
        h.g.scale(sx, 1);
        hall(380, 215, SHORT);
        man(92, 215 / 3.1, 1.9, 1.9, TEAL, false);
        man(-52, 215 / 2.1, 2.8, 2.8, RED_MAN, false);
        h.g.setComposite(was);
        h.g.setTransform(old);
    }

    // ---- 7 zoom ----

    private static void zoom() {
        int mag = Math.max(1, Zoom.base);
        double w = 440.0 / mag, hh = 250.0 / mag;
        h.rect(0, 0, 480, 672, BG);
        h.text("Normal view", 20, 14, 14, false, 0xFFD5DBE0);
        hallway(20, 38, 440, 206, 240, 132, 1);
        h.frame(20, 38, 440, 206, 2, 0xFF4B545C);
        h.line(240 - w / 2, 141 + hh / 2, 20, 282, 1.2, alpha(accent, .6));
        h.line(240 + w / 2, 141 + hh / 2, 460, 282, 1.2, alpha(accent, .6));
        h.rect(240 - w / 2, 141 - hh / 2, w, hh, alpha(accent, .1));
        h.frame(240 - w / 2, 141 - hh / 2, w, hh, 1.5, accent);
        hallway(20, 282, 440, 250, 240, 407 - 9 * mag, mag);
        h.frame(20, 282, 440, 250, 2.5, accent);
        h.rect(232, 406, 16, 1.5, WHITE);
        h.rect(239.2, 399, 1.5, 16, WHITE);
        h.rect(390, 292, 60, 34, 0xCC000000);
        h.center(mag + "x", 420, 296, 21, true, accent);
        String k = Zoom.key == 0 ? "No zoom key set" : "Holding " + key(Zoom.key);
        double kw = Hd.width(k, 14, true) + 24;
        box(240 - kw / 2, 250, kw, 26, BG, Zoom.key == 0 ? RED : EDGE);
        h.center(k, 240, 254, 14, true, Zoom.key == 0 ? 0xFFFF8C7A : WHITE);
        hot.add("Magnification", 20, 282, 440, 250);
        hot.add("Hold to zoom", 240 - kw / 2, 250, kw, 26);

        String[] titles = {"Scroll to adjust", "Smooth transition", "Scale sensitivity"};
        boolean[] on = {Zoom.scroll, Zoom.smooth, Zoom.slow};
        String[] says = {on[0] ? "Wheel adjusts" : "Wheel ignored", on[1] ? "Eases in and out" : "Jumps at once", on[2] ? "Slower mouse" : "Full mouse speed"};
        for (int i = 0; i < 3; i++) {
            double x = 20 + i * 150, y = 548;
            box(x, y, 140, 104, BOX, on[i] ? accent : EDGE);
            h.center(says[i], x + 70, y + 76, 14, on[i], on[i] ? WHITE : DIM);
            hot.add(titles[i], x, y, 140, 104);
            int grey = 0xFF59636B, light = 0xFFD8DEE3;
            if (i == 0) {
                box(x + 54, y + 12, 32, 50, 0xFF2A3138, on[0] ? light : grey);
                h.rect(x + 54, y + 38, 32, 1.5, on[0] ? light : grey);
                h.rect(x + 66, y + 18, 8, 15, on[0] ? accent : grey);
                if (on[0]) {
                    path(2.5, accent, x + 98, y + 30, x + 106, y + 21, x + 114, y + 30);
                    path(2.5, accent, x + 98, y + 44, x + 106, y + 53, x + 114, y + 44);
                    h.center("+/-", x + 32, y + 28, 15, true, accent);
                } else path(3, RED, x + 46, y + 62, x + 94, y + 12);
            } else if (i == 1) {
                path(1.5, grey, x + 20, y + 12, x + 20, y + 62, x + 122, y + 62);
                if (on[1]) {
                    Path2D curve = new Path2D.Double();
                    curve.moveTo(x + 21, y + 60);
                    curve.curveTo(x + 72, y + 60, x + 64, y + 18, x + 120, y + 18);
                    h.stroke(curve, 3, accent);
                } else path(3, light, x + 21, y + 60, x + 70, y + 60, x + 70, y + 18, x + 120, y + 18);
            } else {
                h.rect(x + 14, y + 22, 22, 32, light);
                h.rect(x + 20, y + 26, 4, 9, on[2] ? accent : grey);
                double to = on[2] ? x + 70 : x + 124;
                path(3, on[2] ? accent : light, x + 42, y + 38, to, y + 38);
                path(3, on[2] ? accent : light, to - 8, y + 30, to, y + 38, to - 8, y + 46);
                if (on[2]) for (double q = x + 76; q < x + 124; q += 10) h.rect(q, y + 37, 5, 2, grey);
            }
        }
    }

    private static void hallway(double x, double y, double w, double hh, double cx, double cy, double s) {
        Shape clip = h.g.getClip();
        AffineTransform old = h.g.getTransform();
        h.g.clip(new Rectangle2D.Double(x, y, w, hh));
        h.rect(x, y, w, hh, 0xFF08090C);
        h.g.translate(cx, cy);
        h.g.scale(s, s);
        hall(380, 210, LONG);
        man(0, 15, .375, .375, RED_MAN, false);
        h.g.setTransform(old);
        h.g.setClip(clip);
    }

    // ---- 3 style ----

    private static void style() {
        h.rect(0, 0, 480, 672, 0xFF07090B);
        for (int i = 0; i < Hd.THEMES.length; i++) {
            Hd.Theme t = Hd.THEMES[i];
            boolean on = i == Math.floorMod(Prefs.theme, Hd.THEMES.length);
            double x = 24, y = 18 + i * 129;
            h.rect(x, y, 432, 118, t.page());
            h.rect(x, y, 432, 28, t.bar());
            h.rect(x, y + 28, 96, 90, t.side());
            h.rect(x, y + 28, 432, 1, t.line());
            h.rect(x + 96, y + 28, 1, 90, t.line());
            h.text(Menu.themes[i], x + 12, y + 5, 16, true, t.accent());
            if (on) h.text("In use", x + 24 + Hd.width(Menu.themes[i], 16, true), y + 7, 13, false, t.text());
            box(x + 290, y + 7, 112, 15, t.page(), t.line());
            h.rect(x + 296, y + 13, 46, 3, t.muted());
            path(1.5, t.muted(), x + 412, y + 10, x + 421, y + 19);
            path(1.5, t.muted(), x + 421, y + 10, x + 412, y + 19);
            if (i == 4) for (int b = 0; b < 5; b++) { // the ornaments of this theme
                h.rect(x + 176 + b * 20, y, 1, 7 + b % 3 * 4, 0xFFD69F6B);
                h.rect(x + 173 + b * 20, y + 7 + b % 3 * 4, 7, 7, b % 2 == 0 ? 0xFFD2394B : 0xFF8AD9AD);
            }
            for (int r = 0; r < 5; r++) {
                if (r == 1) h.rect(x, y + 34 + r * 16, 96, 15, t.accent());
                h.rect(x + 11, y + 38 + r * 16, 7, 7, r == 1 ? t.onAccent() : t.accent());
                h.rect(x + 25, y + 40 + r * 16, new int[]{42, 54, 34, 48, 38}[r], 3.5, r == 1 ? t.onAccent() : t.muted());
            }
            Shape clip = h.g.getClip();
            AffineTransform old = h.g.getTransform();
            h.g.clip(new Rectangle2D.Double(x + 106, y + 37, 124, 72));
            h.g.translate(x + 168, y + 70);
            h.g.scale(.28, .28);
            hall(330, 200, SHORT);
            h.g.setTransform(old);
            man(x + 168, y + 104, 1.6, 1.6, i % 2 == 0 ? RED_MAN : TEAL, false);
            h.g.setClip(clip);
            h.frame(x + 151, y + 48, 34, 58, 1.5, t.accent());
            h.rect(x + 240, y + 36, 180, 22, t.hover());
            int[] w = {74, 58, 86};
            for (int r = 0; r < 3; r++) {
                double ry = y + 40 + r * 24;
                h.rect(x + 248, ry + 2, w[r], 4, t.text());
                h.rect(x + 248, ry + 9, w[r] * .7, 3, t.muted());
                h.rect(x + 400, ry, 13, 13, r == 1 ? t.line() : t.accent());
                if (r != 1) path(2, t.onAccent(), x + 402.5, ry + 6.5, x + 405.5, ry + 9.5, x + 410.5, ry + 3.5);
            }
            h.frame(on ? x - 6 : x, on ? y - 6 : y, on ? 444 : 432, on ? 130 : 118, on ? 3 : 1, on ? t.accent() : t.line());
            hot.add(i == 4 ? "Christmas" : "Theme", x, y, 432, 118);
        }
    }

    // ---- 6 Kuudra ----

    private static void kuudra() {
        fade(0, 0, 480, 672, 0xFF12080A, 0xFF5A1A0C);
        for (int i = 0; i < 13; i++) {
            double tall = 60 + rnd(i + 3) * 130, x = i * 38 - 6;
            h.rect(x, 335 - tall, 38, tall, mix(0xFF2A1012, 0xFF120709, rnd(i)));
            h.rect(x, 335 - tall, 38, 3, 0xFF4A1C18);
            h.rect(x + 30, 335 - tall, 8, tall, 0xFF0E0506);
        }
        double y = 325;
        int k = 40;
        for (int r = 0; r < 9; r++) { // lava, wider cells toward the front
            double tall = 9 + r * 2.8, w = 26 + r * 7;
            for (double x = -(r % 2 * w / 2); x < 480; x += w) {
                double t = rnd(k++);
                h.rect(x, y, w + .5, tall + .5, t > .8 ? 0xFFFFC04A : mix(0xFFD9480F, 0xFFFF8A1F, t));
                if (t < .3) h.rect(x + w * .2, y + tall * .4, w * .5, tall * .3, 0xFFA62F0A);
            }
            y += tall;
        }
        glow(240, 340, 240, 0xFFFF7A1C, .45);
        // The boss
        double bx = 140, by = 170, bs = 184, d = 34, c = bs / 8;
        h.poly(0xFF6B2413, bx, by, bx + d, by - d, bx + bs + d, by - d, bx + bs, by);
        h.poly(0xFF240A07, bx + bs, by, bx + bs + d, by - d, bx + bs + d, by + bs - d, bx + bs, by + bs);
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                double t = rnd(i * 8 + j + 90);
                h.rect(bx + j * c, by + i * c, c + .3, c - 3, t > .86 ? 0xFFC9470F : mix(0xFF4E1A10, 0xFF2A0C08, t));
                if (t > .86) h.rect(bx + j * c + 6, by + i * c + 5, c - 12, c - 13, 0xFFFF9A2E);
                else h.rect(bx + j * c, by + i * c, c + .3, 2, 0xFF74301C);
            }
            double yy = by + i * c + c - 3;
            h.rect(bx, yy, bs, 3, i % 2 == 1 ? 0xFFFF7A1C : 0xFFE2560F);
            h.poly(0xFFA83A0C, bx + bs, yy, bx + bs + d, yy - d, bx + bs + d, yy + 3 - d, bx + bs, yy + 3);
        }
        for (double e : new double[]{bx + c, bx + 5 * c}) {
            h.rect(e, by + 2 * c, c * 2, c * 1.6, 0xFF1A0503);
            h.rect(e + 4, by + 2 * c + 4, c * 2 - 8, c * 1.6 - 8, 0xFFFFCF4A);
            h.rect(e + c - 5, by + 2 * c + 4, 10, c * 1.6 - 8, 0xFF7A1A05);
        }
        h.rect(bx + c * 1.5, by + 5 * c, c * 5, c * 1.5, 0xFF160403);
        for (int j = 0; j < 5; j++) h.rect(bx + c * (1.7 + j), by + 5 * c, c * .6, c * .55, 0xFFFF9A2E);
        h.rect(bx - 14, by + bs - 7, bs + d + 20, 9, 0xFFFFB03A);
        // Platform and pillars
        h.rect(0, 470, 480, 202, 0xFF1D1416);
        h.rect(0, 470, 480, 5, 0xFF57302A);
        for (int r = 0; r < 8; r++) {
            double yy = 475 + r * 26, w = 50 + r * 8;
            for (double x = 240 - w * 6 - (r % 2 == 1 ? w / 2 : 0); x < 480; x += w) {
                h.rect(x + 1, yy + 1, w - 2, 24, mix(0xFF33262A, 0xFF1F1619, rnd(k++)));
                h.rect(x + 1, yy + 1, w - 2, 1.5, 0xFF4A363A);
            }
        }
        for (int p = 0; p < 2; p++) for (int i = 0; i < 6 - p; i++) {
            double x = p == 0 ? 26 : 394, yy = 462 - i * 34;
            h.rect(x, yy, 60, 34, mix(0xFF3B3439, 0xFF262026, rnd(i + (int) x)));
            h.rect(x, yy, 60, 3, 0xFF5A4E55);
            h.rect(x + 46, yy, 14, 34, 0xFF171317);
        }
        man(226, 566, 2.4, 2.4, TEAL, true);
        for (int i = 0; i < 16; i++) h.rect(30 + rnd(i + 7) * 420, 130 + rnd(i + 31) * 300, 3, 3, i % 2 == 1 ? 0xFFFFB03A : 0xFFFF7A1C);

        boolean points = nic.kuudra.Waypoints.enabled();
        if (points && Extras.graphics) {
            marker(39, 372, "Supply 1");
            marker(398, 390, "Supply 2");
            marker(312, 500, "Cannon");
        }
        hot.add("Waypoints", 300, 440, 90, 100);
        hot.add("Waypoints", 20, 320, 90, 90);

        box(20, 20, 176, 94, 0xE60B0709, alpha(accent, .7));
        String[] titles = {"Runs", "Runs restarted", "Runs failed"};
        int[] n = {nic.kuudra.Tracker.runs(), nic.kuudra.Tracker.restarts(), nic.kuudra.Tracker.failures()};
        for (int i = 0; i < 3; i++) {
            h.text(titles[i], 32, 29 + i * 27, 15, false, 0xFFE4D8D4);
            h.right("" + n[i], 184, 28 + i * 27, 16, true, accent);
            hot.add(titles[i], 20, 24 + i * 27, 176, 27);
        }
        String saved = points ? nic.kuudra.Waypoints.size() + " waypoints saved" : "Waypoints are off";
        double sw = Hd.width(saved, 14, false) + 22;
        box(460 - sw, 20, sw, 30, 0xE60B0709, points ? alpha(accent, .7) : EDGE);
        h.center(saved, 460 - sw / 2, 26, 14, false, points ? WHITE : DIM);
        hot.add("Manage waypoints", 460 - sw, 20, sw, 30);

        boolean reply = nic.kuudra.Tracker.party;
        h.rect(20, 592, 440, 60, 0xCC000000);
        party(600, "Tollan", 0xFFFFC04A, "!deathcount");
        if (reply) party(624, "Ashwick", 0xFF7FE0B2, "Deaths this session: 0");
        else h.text("No reply", 32, 624, 15, false, DIM);
        hot.add("Party !deathcount", 20, 592, 440, 60);
        if (!Extras.graphics) {
            h.rect(156, 560, 168, 24, 0xE00B0E11);
            h.center("NIC graphics are off", 240, 565, 13, false, 0xFFD5DBE0);
        }
    }

    private static void marker(double x, double y, String name) {
        double s = 36, k = 11;
        h.poly(alpha(accent, .5), x, y, x + k, y - k, x + s + k, y - k, x + s, y);
        h.poly(alpha(mix(accent, BLACK, .35), .5), x + s, y, x + s + k, y - k, x + s + k, y + s - k, x + s, y + s);
        h.rect(x, y, s, s, alpha(accent, .35));
        h.frame(x, y, s, s, 2, accent);
        path(2, accent, x, y, x + k, y - k, x + s + k, y - k, x + s + k, y + s - k, x + s, y + s);
        path(2, accent, x + s, y, x + s + k, y - k);
        double w = Hd.width(name, 14, true) + 16, cx = Math.clamp(x + 23, w / 2 + 4, 476 - w / 2);
        h.rect(cx - w / 2, y - k - 28, w, 23, 0xD90B0709);
        h.center(name, cx, y - k - 25, 14, true, WHITE);
    }

    private static void party(double y, String who, int color, String said) {
        double x = 32;
        String[] parts = {"Party > ", who, ": " + said};
        int[] colors = {0xFF6EA8FF, color, WHITE};
        for (int i = 0; i < 3; i++) {
            h.text(parts[i], x, y, 15, false, colors[i]);
            x += Hd.width(parts[i], 15, false);
        }
    }

    // ---- 21 Snowtris ----

    private static final Map<Character, Integer> TILES = Map.of('I', 0xFF52C8DC, 'O', 0xFFE8C44C, 'T', 0xFFB070DC, 'S', 0xFF68C260, 'Z', 0xFFDC5A56, 'J', 0xFF5A7EE0, 'L', 0xFFE2904A);
    private static final Map<Character, int[][]> PIECES = Map.of('I', new int[][]{{0, 0}, {1, 0}, {2, 0}, {3, 0}}, 'O', new int[][]{{0, 0}, {1, 0}, {0, 1}, {1, 1}}, 'T', new int[][]{{0, 0}, {1, 0}, {2, 0}, {1, 1}},
            'S', new int[][]{{1, 0}, {2, 0}, {0, 1}, {1, 1}}, 'Z', new int[][]{{0, 0}, {1, 0}, {1, 1}, {2, 1}}, 'L', new int[][]{{2, 0}, {0, 1}, {1, 1}, {2, 1}});

    private static void tile(double x, double y, double s, int c) {
        h.rect(x + .5, y + .5, s - 1, s - 1, c);
        h.rect(x + .5, y + .5, s - 1, s * .16, mix(c, WHITE, .4));
        h.rect(x + s * .82, y + .5, s * .18 - .5, s - 1, mix(c, BLACK, .25));
        h.rect(x + .5, y + s * .82, s - 1, s * .18 - .5, mix(c, BLACK, .4));
    }

    private static void piece(char p, double cx, double cy, double s, boolean turn) {
        int w = 0, t = 0;
        for (int[] q : PIECES.get(p)) { w = Math.max(w, turn ? 1 - q[1] + 1 : q[0] + 1); t = Math.max(t, turn ? q[0] + 1 : q[1] + 1); }
        for (int[] q : PIECES.get(p)) tile(cx - w * s / 2 + (turn ? 1 - q[1] : q[0]) * s, cy - t * s / 2 + (turn ? q[0] : q[1]) * s, s, TILES.get(p));
    }

    private static void flux() {
        double cell = 21, fx = 124, fy = 20;
        int light = 0xFFD5DBE0;
        h.rect(0, 0, 480, 672, BG);
        box(fx - 3, fy - 3, 216, 426, 0xFF080A0C, 0xFF59636C);
        for (int i = 1; i < 10; i++) h.rect(fx + i * cell, fy, 1, 420, 0xFF1A1F24);
        for (int i = 1; i < 20; i++) h.rect(fx, fy + i * cell, 210, 1, 0xFF1A1F24);
        String[] stack = {"J.........", "JJJ....SS.", "ZZLL..SSTT", "OOLZ.SSTTT", "OOLZZ.OOJJ", "IIII.ZOOJJ"};
        for (int r = 0; r < 6; r++) for (int c = 0; c < 10; c++) if (stack[r].charAt(c) != '.') tile(fx + c * cell, fy + (14 + r) * cell, cell, TILES.get(stack[r].charAt(c)));
        boolean instant = Handling.sdf >= 41;
        int purple = TILES.get('T');
        double top = fy + 8 * cell, trail = instant ? 8 * cell : 6 + (Handling.sdf - 1) / 39.0 * (8 * cell - 12);
        for (int i = 0; i < 3; i++) {
            double t = trail * (i == 1 ? 1 : .8);
            fade(fx + (3 + i) * cell + 2, top - t, cell - 4, t, 0x00B070DC, 0xC0D9B0F5);
            if (instant) h.rect(fx + (3 + i) * cell + 2, top + (i == 1 ? 2 : 1) * cell, cell - 4, 6 * cell, alpha(purple, .4));
        }
        for (int[] q : PIECES.get('T')) {
            double x = fx + (3 + q[0]) * cell;
            h.rect(x + 1.5, fy + (15 + q[1]) * cell + 1.5, cell - 3, cell - 3, alpha(purple, .16));
            h.frame(x + 1.5, fy + (15 + q[1]) * cell + 1.5, cell - 3, cell - 3, 1.5, purple);
            tile(x, fy + (8 + q[1]) * cell, cell, purple);
        }
        h.right(instant ? "Instant drop" : "Drop " + Handling.sdf + "x", fx + 204, fy + 5, 13, true, 0xFFD9B0F5);
        hot.add("SDF", fx + 40, fy, 170, 380);

        // Left side: buffered turn, order, hard drop guard
        int turn = Handling.irs;
        box(20, 17, 92, 124, BOX, EDGE);
        h.center("Next turn", 66, 23, 13, false, DIM);
        piece('L', 64, 78, 16, turn > 0);
        if (turn > 0) {
            path(2, accent, 100, 66, 100, 50, 88, 50);
            path(2, accent, 93, 45, 88, 50, 93, 55);
        }
        h.center(new String[]{"No buffer", "Hold to turn", "Tap to turn"}[Math.clamp(turn, 0, 2)], 66, 118, 13, turn > 0, turn > 0 ? accent : DIM);
        hot.add("Rotation buffering (IRS)", 20, 17, 92, 124);
        boolean soft = Handling.priority;
        box(20, 151, 92, 128, BOX, EDGE);
        h.center(soft ? "Down first" : "Side first", 66, 157, 14, true, soft ? accent : light);
        for (int i = 0; i < 9; i++) h.rect(36 + i % 3 * 20, 181 + i / 3 * 20, 19, 19, 0xFF1F252B);
        tile(36, 181, 19, purple);
        h.rect(76, 221, 19, 19, alpha(purple, .3));
        h.frame(76, 221, 19, 19, 1.5, purple);
        int c = soft ? accent : light;
        if (soft) { path(2.5, c, 45, 202, 45, 230, 73, 230); path(2.5, c, 67, 224, 73, 230, 67, 236); }
        else { path(2.5, c, 57, 190, 86, 190, 86, 218); path(2.5, c, 80, 212, 86, 218, 92, 212); }
        h.center("if both are due", 66, 254, 12, false, DIM);
        hot.add("Prefer soft drop over movement", 20, 151, 92, 128);
        boolean guard = Handling.protect;
        box(20, 289, 92, 154, BOX, EDGE);
        h.center("Hard drop", 66, 295, 13, false, light);
        c = guard ? 0xFF77818A : 0xFFFF8C7A;
        path(3.5, c, 66, 316, 66, 352);
        path(3.5, c, 56, 342, 66, 352, 76, 342);
        if (guard) h.rect(36, 362, 60, 8, accent);
        else { h.rect(36, 365, 14, 2, 0xFF5C666F); h.rect(82, 365, 14, 2, 0xFF5C666F); }
        tile(46, 378, 20, TILES.get('O'));
        tile(66, 378, 20, TILES.get('O'));
        h.center(guard ? "100 ms guard" : "No guard", 66, 420, 13, guard, guard ? accent : DIM);
        hot.add("Prevent accidental hard drops", 20, 289, 92, 154);

        // Right side
        box(346, 17, 114, 236, BOX, EDGE);
        h.text("Next", 358, 24, 14, false, DIM);
        char[] next = {'S', 'I', 'Z', 'O'};
        for (int i = 0; i < 4; i++) piece(next[i], 403, 74 + i * 48, 17, false);
        box(346, 263, 114, 84, BOX, EDGE);
        h.text("Lines", 358, 273, 14, false, DIM);
        h.right("14 / 40", 450, 273, 14, true, WHITE);
        h.text("Time", 358, 311, 14, false, DIM);
        h.right("0:21.60", 450, 311, 14, true, WHITE);
        hot.add("Snowtris", 346, 17, 114, 330);
        int vol = Prefs.fluxVolume;
        box(346, 357, 114, 86, BOX, EDGE);
        h.poly(vol > 0 ? 0xFFDFE5EA : 0xFF66707A, 356, 382, 364, 382, 373, 373, 373, 405, 364, 396, 356, 396);
        if (vol > 0) for (int i = 0; i < 10; i++) h.rect(380 + i * 7.3, 397 - i * 2.3, 5, 7 + i * 2.3, vol > i * 10 ? accent : 0xFF2B333A);
        else { path(3, RED, 386, 380, 402, 398); path(3, RED, 402, 380, 386, 398); }
        h.center(vol > 0 ? "Volume " + vol + "%" : "Muted", 403, 419, 14, false, vol > 0 ? light : DIM);
        hot.add("Snowtris volume", 346, 357, 114, 86);

        // What a held key does over the first 500 ms
        double arr = Handling.arr * 5 / 3.0, das = Handling.das * 5 / 3.0, dcd = Handling.dcd * 5 / 3.0;
        String[] lanes = {"Key held", "New piece", "Reverse"};
        for (int i = 0; i < 3; i++) {
            h.text(lanes[i], 20, 484 + i * 58, 14, false, light);
            h.rect(110, 484 + i * 58, 350, 16, 0xFF1B2026);
        }
        h.rect(110, 484, das * .7, 16, 0x47E8EDF1);
        repeat(das, 484, 500, accent, arr);
        h.rect(110, 481, 3, 22, WHITE);
        h.text("DAS " + Handling.ms(Handling.das), 110, 463, 13, false, WHITE);
        h.right(Handling.arr == 0 ? "ARR 0, slides to the wall" : "ARR every " + Handling.ms(Handling.arr), 460, 463, 13, false, accent);
        hot.add("DAS", 20, 460, 200, 44);
        hot.add("ARR", 222, 460, 238, 44);
        h.rect(110, 542, dcd * .7, 16, 0x55FF8C7A);
        repeat(dcd, 542, 500, accent, arr);
        h.rect(110, 539, 3, 22, WHITE);
        h.text(Handling.dcd == 0 ? "DCD 0, moves at once" : "DCD waits " + Handling.ms(Handling.dcd), 110, 521, 13, false, light);
        hot.add("DCD", 20, 518, 440, 44);
        boolean cancel = Handling.cancel;
        repeat(0, 600, 122, 0xFF7D8891, arr);
        if (cancel) h.rect(204, 600, Math.min(das * .7, 256), 16, 0x47E8EDF1);
        repeat(134 + (cancel ? das : 4), 600, 500, accent, arr);
        h.rect(201, 597, 3, 22, WHITE);
        h.text(cancel ? "DAS starts again" : "Keeps moving at once", 201, 579, 13, false, cancel ? accent : light);
        hot.add("Cancel DAS on direction change", 20, 576, 440, 44);
        h.text("0 ms", 110, 626, 13, false, DIM);
        h.right("500 ms", 460, 626, 13, false, DIM);
    }

    /** One mark for each step from this time on, or a full bar if there is no wait between them. */
    private static void repeat(double from, double y, double to, int c, double arr) {
        if (from >= to) return;
        if (arr <= 0) { h.rect(110 + from * .7, y, (to - from) * .7, 16, c); return; }
        double w = Math.clamp(arr * .7 * .5, .6, 4);
        for (double t = from; t <= to - 4; t += arr) h.rect(110 + t * .7, y, w, 16, c);
    }

    // ---- 8 chat ----

    private static void chat() {
        String[][] lines = {{"[Party] ", "Tollan: ", "portal is open on the north side"}, {"", "Verdane: ", "selling a rare bow, 40 crowns"}, {"", "", "Moss_Knight was slain by Hobgoblin"},
                {"", "Brindlow: ", "meet at the library, second floor"}, {"", "", "The zone moves in 45 seconds"}, {"", "Oakhelm: ", "good fight, well played"}};
        int[] colors = {classColor("Shaman"), classColor("Hunter"), 0, classColor("Sorcerer"), 0, classColor("Knight")}, plain = {WHITE, WHITE, 0xFFFF8A80, WHITE, 0xFFFFD24A, WHITE};
        boolean on = Prefs.copyChat;
        room(.25);
        double top = 390, row = 33;
        h.rect(20, top - 8, 440, row * 6 + 16, 0xB0000000);
        if (on) {
            h.rect(20, top + 3 * row, 440, row, alpha(accent, .28));
            h.rect(20, top + 3 * row, 4, row, accent);
        }
        for (int i = 0; i < 6; i++) {
            double x = 34;
            int[] c = {0xFF6FA8FF, colors[i], plain[i]};
            for (int k = 0; k < 3; k++) {
                h.text(lines[i][k], x, top + i * row + 6, 16, false, c[k]);
                x += Hd.width(lines[i][k], 16, false);
            }
        }
        box(20, 610, 440, 36, 0xCC000000, 0x66FFFFFF);
        h.rect(30, 619, 1.5, 18, WHITE);
        h.text("Press Enter to send", 37, 618, 15, false, 0xFFB9C1BE);
        // Mouse pointer on the pointed line
        double px = 420, py = top + 3 * row + 13;
        h.poly(BLACK, px - 2, py - 4, px + 18, py + 16, px + 11, py + 17, px + 15, py + 27, px + 8, py + 29, px + 4, py + 20, px - 2, py + 25);
        h.poly(WHITE, px, py, px + 13, py + 14, px + 8, py + 15, px + 12, py + 25, px + 9, py + 26, px + 5, py + 16, px, py + 20);
        if (on) {
            double w = Hd.width("Right-click to copy", 15, false) + 24;
            box(456 - w, top + 4 * row + 3, w, 30, 0xFF0B0E11, accent);
            h.center("Right-click to copy", 456 - w / 2, top + 4 * row + 8, 15, false, WHITE);
        } else h.label("Copying is off", 240, 346, 15, false, 0xFFD5DBE0);
        hot.add("Right-click to copy", 20, top, 440, 6 * row);
        if (on && Prefs.copyFeedback) {
            box(20, 334, 118, 38, 0xFF0B0E11, accent);
            tick(33, 346, accent);
            h.text("Copied", 58, 343, 17, true, WHITE);
        }
        hot.add("Copy confirmation", 20, 334, 118, 38);
    }

    // ---- 4 keys ----

    private static final Map<Integer, String> CAPS = new HashMap<>();
    // Code and width of each key, row by row. A negative code is a key that can't be used
    private static final double[][] BOARD = {{41, 1, 30, 1, 31, 1, 32, 1, 33, 1, 34, 1, 35, 1, 36, 1, 37, 1, 38, 1, 39, 1, 45, 1, 46, 1, 42, 2}, {43, 1.5, 20, 1, 26, 1, 8, 1, 21, 1, 23, 1, 28, 1, 24, 1, 12, 1, 18, 1, 19, 1, 47, 1, 48, 1, 49, 1.5},
            {57, 1.75, 4, 1, 22, 1, 7, 1, 9, 1, 10, 1, 11, 1, 13, 1, 14, 1, 15, 1, 51, 1, 52, 1, 40, 2.25}, {225, 2.25, 29, 1, 27, 1, 6, 1, 25, 1, 5, 1, 17, 1, 16, 1, 54, 1, 55, 1, 56, 1, 229, 2.75},
            {224, 1.25, 227, 1.25, 226, 1.25, 44, 6.25, 230, 1.25, 231, 1.25, 101, 1.25, 228, 1.25}};
    static {
        for (int i = 0; i < 26; i++) CAPS.put(4 + i, "" + (char) ('A' + i));
        for (int i = 0; i < 10; i++) CAPS.put(30 + i, "" + (i + 1) % 10);
        Object[] rest = {40, "Enter", 41, "Esc", 42, "Back", 43, "Tab", 44, "Space", 45, "-", 46, "=", 47, "[", 48, "]", 49, "\\", 51, ";", 52, "'", 53, "`", 54, ",", 55, ".", 56, "/", 57, "Caps",
                224, "Ctrl", 225, "Shift", 226, "Alt", 227, "Win", 228, "R Ctrl", 229, "R Shift", 230, "R Alt", 231, "R Win", 101, "Menu"};
        for (int i = 0; i < rest.length; i += 2) CAPS.put((Integer) rest[i], (String) rest[i + 1]);
    }

    private static void keys() {
        String kast = "";
        try { kast = com.kast1ent.kastsize.client.KastSizeClient.menuKey().getTranslatedKeyMessage().getString(); } catch (LinkageError | RuntimeException e) { } // not registered yet
        String[] titles = {"Open NIC", "Map key", "Toggle ESP", "Toggle roster", "Roster settings", "Clicker key", "Killswitch key", "Hold to zoom", "KastSize menu"};
        String[] names = {"Open NIC", "Big map", "Toggle ESP", "Player list", "List settings", "Auto clicker", "Killswitch", "Hold to zoom", "KastSize menu"};
        int[] codes = {Prefs.menuKey, Extras.mapKey, Prefs.espKey, Prefs.rosterKey, Prefs.rosterMenu, Extras.clickerKey, Extras.killKey, Zoom.key, 0};
        Map<Integer, String> used = new HashMap<>();
        for (int i = 0; i < 8; i++) if (codes[i] != 0) used.put(codes[i], titles[i]);
        for (int i = 0; i < 3; i++) if (ChatKeys.keys[i] != 0) used.put(ChatKeys.keys[i], "Shortcut " + (i + 1));
        for (var e : CAPS.entrySet()) if (e.getValue().equalsIgnoreCase(kast)) used.put(e.getKey(), titles[8]);

        h.rect(0, 0, 480, 672, BG);
        h.rect(20, 24, 440, 174, 0xFF07090B);
        h.rect(20, 20, 440, 172, 0xFF262C32);
        h.rect(20, 20, 440, 2, 0xFF4A545D);
        h.rect(25, 27, 430, 160, 0xFF0E1114);
        double unit = 28.3;
        for (int r = 0; r < 5; r++) {
            double x = 29, y = 32 + r * 30.6;
            for (int i = 0; i < BOARD[r].length; i += 2) {
                int code = (int) BOARD[r][i];
                double w = BOARD[r][i + 1] * unit - 2;
                String lit = used.get(code), cap = CAPS.get(code).replace("R ", "");
                cap(x, y, w, 28, lit != null, cap, cap.length() > 1 ? 11.5 : 14);
                if (lit != null) hot.add(lit, x, y, w, 28);
                x += w + 2;
            }
        }
        for (int i = 0; i < 9; i++) {
            double x = 20 + i % 3 * 149, y = 208 + i / 3 * 68;
            String k = i == 8 ? kast : key(codes[i]);
            boolean set = !k.isEmpty() && !k.equals("Not Bound");
            box(x, y, 142, 60, set ? 0xFF1A2026 : 0xFF111519, set ? alpha(accent, .75) : 0xFF2A3138);
            h.text(names[i], x + 12, y + 8, 14, false, set ? WHITE : DIM);
            h.text(set ? Hd.fit(k, 118, 19, true) : "Not set", x + 12, y + (set ? 29 : 32), set ? 19 : 14, set, set ? accent : 0xFF7F8991);
            hot.add(titles[i], x, y, 142, 60);
        }
        h.text("Messages", 20, 420, 15, true, 0xFFD5DBE0);
        for (int i = 0; i < 3; i++) {
            double y = 446 + i * 70;
            String k = key(ChatKeys.keys[i]), m = ChatKeys.messages[i];
            cap(20, y, 76, 58, !k.isEmpty(), k.isEmpty() ? "No key" : Hd.fit(k, 66, 17, true), k.isEmpty() ? 14 : 17);
            box(104, y, 356, 58, 0xFF14191E, m.isBlank() ? 0xFF2A3138 : 0xFF4A545D);
            h.text("Message " + (i + 1), 117, y + 9, 13, false, DIM);
            h.text(m.isBlank() ? "Empty" : Hd.fit(m, 330, 16, false), 117, y + 29, 16, false, m.isBlank() ? 0xFF7F8991 : WHITE);
            hot.add("Shortcut " + (i + 1), 20, y, 76, 58);
            hot.add("Message " + (i + 1), 104, y, 356, 58);
        }
    }

    private static void cap(double x, double y, double w, double hh, boolean lit, String s, double size) {
        int c = lit ? accent : 0xFF353D45;
        h.rect(x, y, w, hh, mix(c, BLACK, .45));
        h.rect(x + 2, y + 1, w - 4, hh - 6, c);
        h.rect(x + 2, y + 1, w - 4, 1.5, mix(c, WHITE, .35));
        h.center(s, x + w / 2, y + (hh - 5) / 2 - size * .58, size, lit, lit ? onAccent : 0xFFB4BDC5);
    }

    // ---- 23 salvage ----

    /** Picture, whose class can use it (K, S, H for shaman, a for any, empty for others), star, material it turns into. */
    private record Item(int shape, char cls, boolean star, int gives) { }
    private static final Item[] ITEMS = {new Item(4, 'K', false, 0), new Item(0, ' ', false, 1), new Item(6, 'S', false, 2), new Item(7, 'a', false, 3), new Item(5, 'K', false, 0), new Item(1, ' ', true, 1),
            new Item(6, 'H', false, 2), new Item(3, ' ', false, 1), new Item(4, ' ', false, 0), new Item(2, 'S', false, 1), new Item(7, 'a', false, 3), new Item(8, 'H', false, 2),
            new Item(8, ' ', false, 2), new Item(4, ' ', true, 0), new Item(0, 'K', false, 0), new Item(1, 'S', false, 1), new Item(3, 'H', false, 1), new Item(5, ' ', false, 0)};
    private static final String[] MATERIALS = {"Iron", "Leather", "Essence", "Gems"};
    private static final int[] MATERIAL_COLORS = {0xFFC9D2D8, 0xFFB57A46, 0xFFB07CF0, 0xFF52D8C0};

    private static boolean kept(Item i) {
        boolean friends = Extras.keepKnight || Extras.keepSorcerer || Extras.keepShaman;
        return i.star && Extras.keepReforged || switch (i.cls) {
            case 'K' -> Extras.keepKnight;
            case 'S' -> Extras.keepSorcerer;
            case 'H' -> Extras.keepShaman;
            case 'a' -> Extras.keepAnyClass && friends;
            default -> false;
        };
    }

    private static void item(Item i, double x, double y, double s, int c) {
        if (i.shape < 6) { shape(SLOT_SHAPES[i.shape], x, y, s, c); return; }
        if (i.shape == 6) { // staff
            path(s * .12, 0xFF8A5A30, x + s * .15, y + s * .9, x + s * .68, y + s * .32);
            h.poly(c, x + s * .75, y + s * .05, x + s * .95, y + s * .25, x + s * .75, y + s * .45, x + s * .55, y + s * .25);
        } else if (i.shape == 7) { // ring
            h.stroke(new Ellipse2D.Double(x + s * .2, y + s * .32, s * .6, s * .58), s * .12, 0xFFE0B354);
            h.poly(c, x + s * .5, y + s * .04, x + s * .7, y + s * .2, x + s * .5, y + s * .42, x + s * .3, y + s * .2);
        } else { // bow
            h.stroke(new java.awt.geom.Arc2D.Double(x - s * .1, y + s * .08, s * .85, s * .84, -80, 160, java.awt.geom.Arc2D.OPEN), s * .12, c);
            h.line(x + s * .39, y + s * .08, x + s * .39, y + s * .92, 1.2, 0xFFE6E2D6);
        }
    }

    private static void salvage() {
        room(.55);
        boolean mine = Extras.graphics && Extras.salvageMenu, button = Extras.graphics && Extras.addButtons;
        int panel = mine ? 0xF7121619 : 0xFFC6C6C6, ink = mine ? WHITE : 0xFF3A3A3A, quiet = mine ? 0xFFB4BECB : 0xFF4A4A4A;
        int added = 0;
        int[] gets = new int[4];
        for (Item i : ITEMS) if (!kept(i)) { added++; gets[i.gives] += 2 + i.shape % 2; }
        // Without the button nothing is put in, so there is nothing to get
        double top = 60;
        h.rect(20, top, 440, 392, panel);
        if (mine) h.frame(20, top, 440, 392, 2, accent);
        else {
            h.rect(20, top, 440, 3, WHITE);
            h.rect(20, top, 3, 392, WHITE);
            h.rect(20, top + 389, 440, 3, 0xFF555555);
            h.rect(457, top, 3, 392, 0xFF555555);
        }
        h.text("Salvage", 38, top + 14, mine ? 20 : 16, mine, ink);
        double cell = 44;
        for (int i = 0; i < 24; i++) {
            double x = 38 + i % 6 * cell, y = top + 52 + i / 6 * cell;
            if (mine) box(x, y, 41, 41, 0xFF1D2328, 0xFF343C43);
            else {
                h.rect(x, y, 41, 41, 0xFF8B8B8B);
                h.rect(x, y, 41, 2, 0xFF373737);
                h.rect(x, y, 2, 41, 0xFF373737);
                h.rect(x, y + 39, 41, 2, WHITE);
                h.rect(x + 39, y, 2, 41, WHITE);
            }
            if (i >= ITEMS.length) continue;
            Item it = ITEMS[i];
            boolean keep = kept(it), in = !keep && button;
            if (mine) {
                h.rect(x + 1.5, y + 1.5, 38, 38, alpha(RARE, keep ? .1 : .28));
                h.rect(x + 1.5, y + 36, 38, 3.5, keep ? alpha(RARE, .5) : RARE);
            }
            Composite was = see(keep ? .4 : 1);
            item(it, x + 9, y + 8, 24, mine ? 0xFFA9CBF5 : 0xFFE4ECF3);
            h.g.setComposite(was);
            if (in) h.frame(x, y, 41, 41, 2, accent);
            if (it.star) star(x + 9, y + 10);
            if (keep) lock(x + 26, y + 20);
            String title = it.star ? "Keep reforged items" : switch (it.cls) { case 'K' -> "Keep Knight blues"; case 'S' -> "Keep Sorcerer blues"; case 'H' -> "Keep Shaman blues"; case 'a' -> "Keep any-class blues"; default -> ""; };
            if (!title.isEmpty()) hot.add(title, x, y, 41, 41);
        }
        // You get
        if (mine) {
            box(312, top + 52, 132, 173, 0xFF0C0F12, 0xFF343C43);
            h.text("You get", 324, top + 60, 15, true, accent);
            for (int i = 0; i < 4; i++) {
                double y = top + 90 + i * 32;
                int n = button ? gets[i] : 0;
                h.poly(MATERIAL_COLORS[i], 334, y, 344, y + 6, 344, y + 14, 334, y + 20, 324, y + 14, 324, y + 6);
                h.poly(mix(MATERIAL_COLORS[i], BLACK, .3), 334, y + 10, 344, y + 6, 344, y + 14, 334, y + 20);
                h.text(MATERIALS[i], 352, y + 1, 14, false, n > 0 ? WHITE : 0xFF7F8991);
                h.right("" + n, 436, y + 1, 14, true, n > 0 ? WHITE : 0xFF7F8991);
            }
        }
        double by = top + 246;
        h.text(button ? added + " added, " + (ITEMS.length - added) + " kept" : "Click each item yourself", 38, by, 15, false, quiet);
        if (button) {
            h.rect(38, by + 28, 200, 44, mine ? accent : 0xFF6E6E6E);
            h.rect(38, by + 28, 200, 3, mine ? mix(accent, WHITE, .4) : 0xFFAAAAAA);
            h.rect(38, by + 68, 200, 4, mine ? mix(accent, BLACK, .35) : 0xFF454545);
            h.center("Auto-add", 138, by + 39, 17, true, mine ? onAccent : WHITE);
        } else dashed(38, by + 28, 200, 44, mine ? 0xFF59636B : 0xFF777777);
        hot.add("Salvage and sell", 38, by + 28, 200, 44);
        boolean ready = button && added > 0;
        h.rect(250, by + 28, 194, 44, mine ? ready ? 0xFF2C7A45 : 0xFF252C33 : 0xFF6E6E6E);
        h.rect(250, by + 28, 194, 3, mine ? ready ? 0xFF6FD48C : 0xFF3A434B : 0xFFAAAAAA);
        h.rect(250, by + 68, 194, 4, mine ? 0xFF14181C : 0xFF454545);
        h.center("Salvage", 347, by + 39, 17, true, ready || !mine ? WHITE : 0xFF8B949C);
        // How fast the button works
        double ty = by + 96;
        if (button) {
            h.text("One item every " + Extras.autoAddDelay + " ms", 38, ty, 14, false, quiet);
            h.right(String.format(java.util.Locale.ROOT, "%.1f s in total", added * Extras.autoAddDelay / 1000.0), 442, ty, 14, false, quiet);
            h.rect(38, ty + 24, 406, 14, mine ? 0xFF0C0F12 : 0xFF8B8B8B);
            for (int i = 0; i < added; i++) { // the strip is four seconds long
                double at = i * Extras.autoAddDelay / 4000.0;
                if (at < .99) h.rect(38 + at * 406, ty + 24, 3, 14, mine ? accent : WHITE);
            }
            hot.add("Auto-add delay", 38, ty, 406, 38);
        }

        // Which blues are kept
        String[] names = {"Knight", "Sorcerer", "Shaman", "Any class", "Reforged"}, titles = {"Keep Knight blues", "Keep Sorcerer blues", "Keep Shaman blues", "Keep any-class blues", "Keep reforged items"};
        boolean friends = Extras.keepKnight || Extras.keepSorcerer || Extras.keepShaman;
        boolean[] on = {Extras.keepKnight, Extras.keepSorcerer, Extras.keepShaman, Extras.keepAnyClass && friends, Extras.keepReforged};
        box(20, 468, 440, 124, 0xF0121619, EDGE);
        h.text("Never added by the button", 34, 478, 15, true, WHITE);
        for (int i = 0; i < 5; i++) {
            double x = 34 + i * 83;
            box(x, 508, 78, 70, on[i] ? alpha(accent, .16) : 0xFF1A2026, on[i] ? accent : 0xFF343C43);
            if (on[i]) lock(x + 31, 517);
            else path(2.5, 0xFF7F8991, x + 32, 528, x + 46, 528);
            h.center(names[i], x + 39, 550, 13, on[i], on[i] ? WHITE : DIM);
            hot.add(titles[i], x, 508, 78, 70);
        }
        if (Extras.keepAnyClass && !friends) h.center("Any class needs one of the first three on", 240, 602, 13, false, 0xFFD5DBE0);
        if (!Extras.graphics) off();
    }

    private static void star(double x, double y) {
        double[] p = new double[20];
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5, r = i % 2 == 0 ? 8 : 3.4;
            p[i * 2] = x + Math.sin(a) * r;
            p[i * 2 + 1] = y - Math.cos(a) * r;
        }
        h.stroke(Hd.path(true, p), 2, 0xFF0B0D11);
        h.poly(STAR, p);
    }

    private static void lock(double x, double y) {
        h.rect(x - 2, y - 3, 18, 23, 0xE00B0D11);
        path(2.2, 0xFFDDE3EA, x + 3, y + 9, x + 3, y + 1, x + 11, y + 1, x + 11, y + 9);
        h.rect(x, y + 8, 14, 10, 0xFFFFCB45);
        h.rect(x + 6, y + 11, 2, 4, 0xFF241503);
    }
}
