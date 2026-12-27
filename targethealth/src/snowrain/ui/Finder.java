package snowrain.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.targethealth.client.gear.Materials;
import dev.targethealth.client.gear.PartyRequest;
import dev.targethealth.client.gear.Materials.Source;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.IntConsumer;
import net.minecraft.world.item.ItemStack;


/** The Material finder page of /nic. */
final class Finder {
    private record Hit(double x, double y, double w, double h, IntConsumer run) { }

    private static final int CELL = 88, GAP = 6, ROW = 84, ASK = 96;

    // Everything clickable in the last picture.
    private static final List<Hit> hits = new ArrayList<>();
    private static String search = "", cls = ""; // no class means all of them
    private static boolean typing, all, byName;
    private static int amount = 1;
    private static double matScroll, itemScroll, matMax, itemMax, side;
    // The part of the page a scrolling list may use, null outside one.
    private static double[] area;

    static void open() { Materials.refresh(); }

    static void draw(Hd h, double w, double height, double mx, double my) {
        hits.clear();
        var t = Hd.theme();
        side = Math.round(w * 0.38);
        h.rect(0, 0, side, height, t.side());
        h.rect(side - 1, 0, 1, height, t.line());
        materials(h, t, 20, side - 40, height, mx, my);
        items(h, t, side + 22, w - side - 44, height, mx, my);
        ask(h, t, side + 22, height - ASK, w - side - 44, mx, my);
    }

    private static void materials(Hd h, Hd.Theme t, double x, double w, double height, double mx, double my) {
        h.text("Materials", x, 18, 28, true, t.text());
        h.rect(x, 62, w, 36, t.page());
        h.frame(x, 62, w, 36, 1, typing ? t.accent() : over(mx, my, x, 62, w, 36) ? t.muted() : t.line());
        // The end of a long search stays visible.
        String shown = search;
        while (Hd.width(shown, 15, false) > w - 50) shown = shown.substring(1);
        h.text(search.isEmpty() && !typing ? "Search materials" : shown, x + 12, 72, 15, false, search.isEmpty() ? t.muted() : t.text());
        if (typing) h.rect(x + 13 + Hd.width(shown, 15, false), 71, 1.5, 18, t.accent());
        hit(x, 62, w, 36, b -> { typing = true; if (b == InputConstants.MOUSE_BUTTON_RIGHT) search = ""; });
        if (!search.isEmpty()) {
            double cx = x + w - 18, cy = 80;
            int color = over(mx, my, x + w - 32, 62, 32, 36) ? t.text() : t.muted();
            h.line(cx - 4, cy - 4, cx + 4, cy + 4, 1.6, color);
            h.line(cx - 4, cy + 4, cx + 4, cy - 4, 1.6, color);
            hit(x + w - 32, 62, 32, 36, b -> search = "");
        }

        List<String> names = Materials.names().stream().filter(n -> n.toLowerCase(Locale.ROOT).contains(search.strip().toLowerCase(Locale.ROOT))).toList();
        double top = 110, view = height - top - 16;
        if (names.isEmpty()) {
            if (!Materials.names().isEmpty()) h.text("No material with that name", x, top + 8, 15, false, t.muted());
            matMax = 0;
            return;
        }
        int cols = Math.max(1, (int) ((w - 10 + GAP) / (100 + GAP)));
        double cw = (w - 12 - (cols - 1) * GAP) / cols;
        matMax = Math.max(0, (names.size() + cols - 1) / cols * (CELL + GAP) - GAP - view);
        matScroll = Math.clamp(matScroll, 0, matMax);
        Shape clip = clip(h, x, top, w, view);
        for (int i = 0; i < names.size(); i++) {
            double cx = x + i % cols * (cw + GAP), cy = top + i / cols * (CELL + GAP) - matScroll;
            if (cy + CELL <= top || cy >= top + view) continue;
            String name = names.get(i);
            boolean picked = Materials.WANTED.contains(name);
            h.rect(cx, cy, cw, CELL, picked ? mix(t.page(), t.accent(), 0.2) : t.page());
            h.frame(cx, cy, cw, CELL, picked ? 2 : 1, picked ? t.accent() : over(mx, my, cx, cy, cw, CELL) ? t.muted() : t.line());
            icon(h, t, Materials.icon(name), name, cx + 9, cy + 8, 28);
            int have = Materials.have(name);
            h.right(have > 9999 ? "9999+" : String.valueOf(have), cx + cw - 9, cy + 13, 16, true, have == 0 ? t.muted() : t.text());
            List<String> lines = wrap(name, cw - 16);
            for (int l = 0; l < lines.size(); l++) h.text(lines.get(l), cx + 9, cy + 44 + l * 17, 13.5, false, picked ? t.text() : t.muted());
            hit(cx, cy, cw, CELL, b -> { if (!Materials.WANTED.remove(name)) Materials.WANTED.add(name); itemScroll = 0; });
        }
        unclip(h, clip);
        bar(h, t, x + w - 4, top, view, matScroll, matMax);
    }

    private static void items(Hd h, Hd.Theme t, double x, double w, double height, double mx, double my) {
        List<Source> sources = Materials.sources();
        itemMax = 0;
        double middle = x + w / 2;
        if (sources.isEmpty()) {
            boolean loading = Materials.loading();
            String title = loading ? "Loading…" : Materials.hasPlus() ? "No salvage data yet" : Materials.hasUtils() ? "Nothing to show yet" : "Install Ravengard Plus";
            String hint = loading ? "Ravengard Plus is getting its salvage list" : Materials.hasPlus() ? "Open this page again in a minute, while you are on Ravengard"
                    : Materials.hasUtils() ? "Open the crafting menu once, or install Ravengard Plus" : "The list of what every item salvages into comes from that mod";
            h.center(title, middle, height / 2 - 70, 24, true, t.text());
            h.center(hint, middle, height / 2 - 34, 15, false, t.muted());
            return;
        }
        boolean none = Materials.WANTED.isEmpty();
        h.text(none ? "Material finder" : "Salvage these", x, 18, 28, true, t.text());
        if (none) {
            h.center("Pick a material", middle, height / 2 - 70, 24, true, t.text());
            h.center("Click one or more on the left to see what to salvage for them", middle, height / 2 - 34, 15, false, t.muted());
            return;
        }
        double cw = Hd.width("Clear picks", 14, false);
        h.right("Clear picks", x + w, 29, 14, false, over(mx, my, x + w - cw - 8, 20, cw + 8, 34) ? t.accent() : t.muted());
        hit(x + w - cw - 8, 20, cw + 8, 34, b -> { Materials.WANTED.clear(); itemScroll = 0; });

        double bx = x;
        if (Materials.WANTED.size() > 1) {
            bx = button(h, t, "Any of them", bx, 62, !all, mx, my, b -> { all = false; itemScroll = 0; }) - 1;
            bx = button(h, t, "All of them", bx, 62, all, mx, my, b -> { all = true; itemScroll = 0; }) + 8;
        }
        bx = button(h, t, "Gives most", bx, 62, !byName, mx, my, b -> { byName = false; itemScroll = 0; }) - 1;
        bx = button(h, t, "Name", bx, 62, byName, mx, my, b -> { byName = true; itemScroll = 0; }) + 8;
        List<String> classes = new ArrayList<>(List.of(""));
        TreeSet<String> sorted = new TreeSet<>();
        for (Source s : sources) sorted.addAll(s.classes());
        classes.addAll(sorted);
        if (!classes.contains(cls)) cls = "";
        if (classes.size() > 1) button(h, t, cls.isEmpty() ? "All classes" : capital(cls), bx, 62, !cls.isEmpty(), mx, my, b -> {
            cls = classes.get(Math.floorMod(classes.indexOf(cls) + (b == InputConstants.MOUSE_BUTTON_RIGHT ? -1 : 1), classes.size()));
            itemScroll = 0;
        });

        List<Source> list = select(sources, List.copyOf(Materials.WANTED), all, byName, cls);
        double top = 110, view = height - ASK - top;
        if (list.isEmpty()) {
            h.text("No known item gives that", x, top + 14, 17, true, t.text());
            h.text(all && Materials.WANTED.size() > 1 ? "Try \"Any of them\" or another class" : "Try another class or material", x, top + 40, 15, false, t.muted());
            return;
        }
        itemMax = Math.max(0, list.size() * ROW - view);
        itemScroll = Math.clamp(itemScroll, 0, itemMax);
        Shape clip = clip(h, x, top, w, view);
        for (int i = 0; i < list.size(); i++) {
            double y = top + i * ROW - itemScroll;
            if (y + ROW > top && y < top + view) row(h, t, list.get(i), x, y, w - 14);
        }
        unclip(h, clip);
        bar(h, t, x + w - 4, top, view, itemScroll, itemMax);
    }

    private static void row(Hd h, Hd.Theme t, Source s, double x, double y, double w) {
        h.rect(x, y, w, 1, t.line());
        int rarity = s.rarity() == null ? t.muted() : rarity(s.rarity());
        h.rect(x, y + 14, 54, 54, t.side());
        h.frame(x, y + 14, 54, 54, 1, t.line());
        h.rect(x, y + 65, 54, 3, rarity);
        icon(h, t, s.icon(), s.name(), x + 10, y + 21, 34);
        int owned = Materials.owned(s);
        String have = owned == 0 ? "" : "You have " + owned;
        double haveWidth = owned == 0 ? 0 : Hd.width(have, 14, true) + 12;
        String name = Hd.fit(s.name(), w - 70 - haveWidth, 17, true);
        h.text(name, x + 70, y + 11, 17, true, t.text());
        if (owned > 0) h.text(have, x + 70 + Hd.width(name, 17, true) + 12, y + 13.5, 14, true, t.accent());

        double tx = x + 70;
        if (s.rarity() != null) {
            h.text(capital(s.rarity()), tx, y + 34, 14, false, rarity);
            tx += Hd.width(capital(s.rarity()), 14, false) + 10;
        }
        String about = s.classes().isEmpty() ? "Any class" : String.join(", ", s.classes().stream().sorted().map(Finder::capital).toList());
        if (s.gives().containsValue(0)) about += "   Amount not known";
        h.text(Hd.fit(about, x + w - tx, 14, false), tx, y + 34, 14, false, t.muted());

        // Picked materials first
        List<Map.Entry<String, Integer>> gives = s.gives().entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<String, Integer> e) -> !Materials.WANTED.contains(e.getKey())).thenComparing(e -> -e.getValue())).toList();
        double gx = x + 70;
        for (int i = 0; i < gives.size(); i++) {
            var e = gives.get(i);
            boolean hot = Materials.WANTED.contains(e.getKey());
            String text = (e.getValue() == 0 ? "" : e.getValue() + " ") + e.getKey();
            ItemStack stack = Materials.icon(e.getKey());
            double lead = stack.isEmpty() ? 0 : 22, width = lead + Hd.width(text, 14.5, hot);
            if (i > 0 && gx + width > x + w - (i < gives.size() - 1 ? 34 : 0)) {
                h.text("+" + (gives.size() - i), gx, y + 56, 14.5, false, t.muted());
                break;
            }
            if (lead > 0) icon(h, t, stack, "", gx, y + 55, 18);
            h.text(text, gx + lead, y + 56, 14.5, hot, hot ? t.accent() : t.muted());
            gx += width + 16;
        }
    }

    /** Which items to show, best first. */
    static List<Source> select(List<Source> sources, List<String> wanted, boolean all, boolean byName, String cls) {
        Comparator<Source> order = Comparator.comparing(Source::name, String.CASE_INSENSITIVE_ORDER);
        if (!byName) order = Comparator.comparingInt((Source s) -> -wanted.stream().mapToInt(m -> s.gives().getOrDefault(m, 0)).sum()).thenComparing(order);
        return sources.stream().filter(s -> all ? s.gives().keySet().containsAll(wanted) : wanted.stream().anyMatch(s.gives()::containsKey))
                .filter(s -> cls.isEmpty() || s.classes().isEmpty() || s.classes().contains(cls)).sorted(order).toList();
    }

    private static void ask(Hd h, Hd.Theme t, double x, double y, double w, double mx, double my) {
        h.rect(x, y, w, 1, t.line());
        Map<String, Integer> needs = needs();
        String message = PartyRequest.build(needs), problem = PartyRequest.problem(needs);
        h.text(Hd.fit(message != null ? "Party chat: " + message : needs.isEmpty() ? "Ask your party for the materials you picked" : "Pick fewer materials to ask your party", w, 14, false),
                x, y + 13, 14, false, t.muted());

        double by = y + 40;
        h.text("Amount", x, by + 9, 15, false, t.text());
        double sx = x + Hd.width("Amount", 15, false) + 14;
        step(h, t, sx, by, -1, mx, my);
        h.rect(sx + 35, by, 54, 36, t.side());
        h.frame(sx + 35, by, 54, 36, 1, t.line());
        h.center(String.valueOf(amount), sx + 62, by + 8, 17, true, t.text());
        step(h, t, sx + 88, by, 1, mx, my);
        h.text("Right-click for 10", sx + 136, by + 10, 13, false, t.muted());

        double bw = 214, bx = x + w - bw;
        boolean ready = problem == null, over = over(mx, my, bx, by, bw, 36);
        h.rect(bx, by, bw, 36, ready ? over ? mix(t.accent(), 0xFFFFFFFF, 0.2) : t.accent() : t.side());
        if (!ready) h.frame(bx, by, bw, 36, 1, t.line());
        h.center(ready ? "Ask party" : problem, bx + bw / 2, by + 9, 15, true, ready ? t.onAccent() : t.muted());
        if (ready) hit(bx, by, bw, 36, b -> { if (b == InputConstants.MOUSE_BUTTON_LEFT) PartyRequest.send(needs()); });
    }

    private static Map<String, Integer> needs() {
        Map<String, Integer> needs = new LinkedHashMap<>();
        for (String m : Materials.WANTED) needs.put(m, amount);
        return needs;
    }

    private static void step(Hd h, Hd.Theme t, double x, double y, int way, double mx, double my) {
        boolean usable = way < 0 ? amount > 1 : amount < 64;
        h.rect(x, y, 36, 36, usable && over(mx, my, x, y, 36, 36) ? t.hover() : t.page());
        h.frame(x, y, 36, 36, 1, t.line());
        int color = usable ? t.text() : t.line();
        h.rect(x + 12, y + 17, 12, 2, color);
        if (way > 0) h.rect(x + 17, y + 12, 2, 12, color);
        hit(x, y, 36, 36, b -> amount = Math.clamp(amount + way * (b == InputConstants.MOUSE_BUTTON_RIGHT ? 10 : 1), 1, 64));
    }

    /** Returns its right edge. */
    private static double button(Hd h, Hd.Theme t, String text, double x, double y, boolean on, double mx, double my, IntConsumer run) {
        double w = Math.round(Hd.width(text, 14.5, on) + 24);
        h.rect(x, y, w, 36, on ? t.accent() : over(mx, my, x, y, w, 36) ? t.hover() : t.page());
        if (!on) h.frame(x, y, w, 36, 1, t.line());
        h.center(text, x + w / 2, y + 9, 14.5, on, on ? t.onAccent() : t.text());
        hit(x, y, w, 36, run);
        return x + w;
    }

    /** Items are drawn over the finished picture and can't be clipped, so one that is partly scrolled away is left out. */
    private static void icon(Hd h, Hd.Theme t, ItemStack stack, String name, double x, double y, double size) {
        if (stack.isEmpty()) {
            if (!name.isEmpty()) h.center(name.substring(0, 1).toUpperCase(Locale.ROOT), x + size / 2, y + size * 0.14, size * 0.6, true, t.muted());
            return;
        }
        if (area != null && (y < area[1] || y + size > area[1] + area[3])) return;
        var at = h.g.getTransform();
        h.icons.add(new Hd.Icon(stack, at.getTranslateX() / h.scale + x, at.getTranslateY() / h.scale + y, size));
    }

    private static Shape clip(Hd h, double x, double y, double w, double height) {
        Shape before = h.g.getClip();
        h.g.clip(new java.awt.geom.Rectangle2D.Double(x, y, w, height));
        area = new double[]{x, y, w, height};
        return before;
    }

    private static void unclip(Hd h, Shape before) {
        h.g.setClip(before);
        area = null;
    }

    private static void bar(Hd h, Hd.Theme t, double x, double y, double view, double scroll, double max) {
        if (max <= 0) return;
        double size = Math.max(30, view * view / (view + max));
        h.rect(x, y, 4, view, t.line());
        h.rect(x, y + (view - size) * scroll / max, 4, size, t.muted());
    }

    /** Two lines at most. */
    private static List<String> wrap(String text, double max) {
        if (Hd.width(text, 13.5, false) <= max) return List.of(text);
        for (int cut = text.lastIndexOf(' '); cut > 0; cut = text.lastIndexOf(' ', cut - 1))
            if (Hd.width(text.substring(0, cut), 13.5, false) <= max) return List.of(text.substring(0, cut), Hd.fit(text.substring(cut + 1), max, 13.5, false));
        return List.of(Hd.fit(text, max, 13.5, false));
    }

    private static int rarity(String name) {
        try {
            return dev.targethealth.client.hud.PlayerGear.color(GearTier.valueOf(name.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Hd.theme().muted();
        }
    }

    private static String capital(String s) { return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1).toLowerCase(Locale.ROOT); }

    private static int mix(int a, int b, double part) {
        int out = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) out = out << 8 | (int) Math.round((a >> shift & 255) * (1 - part) + (b >> shift & 255) * part);
        return out;
    }

    private static boolean over(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && mx < x + w && my >= y && my < y + h && (area == null || my >= area[1] && my < area[1] + area[3]);
    }

    private static void hit(double x, double y, double w, double h, IntConsumer run) {
        double top = area == null ? y : Math.max(y, area[1]), bottom = area == null ? y + h : Math.min(y + h, area[1] + area[3]);
        hits.add(new Hit(x, top, w, bottom - top, run));
    }

    static boolean click(double mx, double my, int button) {
        typing = false;
        if (button != InputConstants.MOUSE_BUTTON_LEFT && button != InputConstants.MOUSE_BUTTON_RIGHT) return false;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (!over(mx, my, hit.x, hit.y, hit.w, hit.h)) continue;
            hit.run.accept(button);
            return true;
        }
        return false;
    }

    static void scroll(double mx, double my, double amount) {
        if (mx < side) matScroll = Math.clamp(matScroll - amount * 47, 0, matMax);
        else itemScroll = Math.clamp(itemScroll - amount * 42, 0, itemMax);
    }

    /** While typing every key belongs to the search, so that no shortcut of the menu goes off. */
    static boolean key(net.minecraft.client.input.KeyEvent e) {
        if (!typing) return false;
        if (e.key() == InputConstants.KEY_ESCAPE || e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) typing = false;
        else if (e.key() == InputConstants.KEY_BACKSPACE && !search.isEmpty()) {
            search = e.hasControlDown() ? "" : search.substring(0, search.length() - 1);
            matScroll = 0;
        }
        return true;
    }

    static boolean type(net.minecraft.client.input.CharacterEvent e) {
        if (!typing) return false;
        if (search.length() < 40 && !Character.isISOControl(e.codepoint()) && Character.isBmpCodePoint(e.codepoint())) search += e.codepointAsString();
        matScroll = 0;
        return true;
    }

    static boolean typing() { return typing; }
}
