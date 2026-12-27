package dev.targethealth.client.gear;

import com.mojang.blaze3d.platform.InputConstants;
import dev.targethealth.client.Extras;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;
import snowrain.ui.Hd;

/** NIC's own look for the server's salvage menu. The server's container stays open below it, and every move is a normal click in there. */
public final class SalvageMenu {
    static final int W = 1240, H = 760, LEFT = 780, COLS = 11, CELL = 60, STEP = 66;
    private static final int GRID_TOP = 134, GRID_BOTTOM = 634, DARK = 0xB0000000;
    private static final long SECOND = 1_000_000_000L;
    private static final String[] FILTERS = {"All", "Weapons", "Armor", "Other"};
    private static final Pattern MATERIAL = Pattern.compile("^- *(.+?) *\\(([0-9,]+)\\)$");

    /** One item as shown. slot is the menu's slot number, lock why it can't go in, bulk whether Add wanted may take it. */
    record Item(int slot, ItemStack stack, boolean in, String name, String group, String rarity, int price, boolean star,
                String lock, boolean bulk, Map<String, Integer> gives) {
        boolean wanted() { return gives.keySet().stream().anyMatch(Materials.WANTED::contains); }
    }

    private record Hit(double x, double y, double w, double h, Runnable action) {
        boolean has(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    /** The two clicks of the Salvage button. */
    static final class Confirm {
        private List<ItemStack> box;
        private long at;

        boolean armed(List<ItemStack> now, long time) {
            if (box != null && (time - at > 3 * SECOND || !same(box, now))) box = null;
            return box != null;
        }

        /** True when this click may salvage. A double click is one click, else it would skip the question. */
        boolean press(List<ItemStack> now, long time) {
            if (now.isEmpty()) return false;
            if (!armed(now, time)) {
                box = now.stream().map(ItemStack::copy).toList();
                at = time;
                return false;
            }
            if (time - at < 300_000_000L) return false;
            box = null;
            return true;
        }

        private static boolean same(List<ItemStack> a, List<ItemStack> b) {
            if (a.size() != b.size()) return false;
            for (int i = 0; i < a.size(); i++)
                if (a.get(i).getCount() != b.get(i).getCount() || !ItemStack.isSameItemSameComponents(a.get(i), b.get(i))) return false;
            return true;
        }
    }

    private static SalvageMenu open; // of the salvage screen that is open now
    private static boolean logged;

    private final AbstractContainerScreen<?> screen;
    private final Hd hd = new Hd();
    private final Confirm confirm = new Confirm();
    private final List<Hit> hits = new ArrayList<>(), cells = new ArrayList<>();
    private final List<ItemStack> seen = new ArrayList<>();
    private boolean off;
    private Batch batch;
    private boolean taking;
    private int age, noteTicks, scroll, maxScroll, carrying;
    private long stepped, buttonSeen = System.nanoTime();
    private String painted = "", itemsKey = "";
    private double scale = 1, left, top;

    // What draw shows. Package-private for the test.
    List<Item> items = List.of();
    Map<String, Integer> totals = Map.of();
    Item hover;
    String filter = "All", note;
    boolean armed;

    SalvageMenu(AbstractContainerScreen<?> screen) { this.screen = screen; }

    // ---- called by the mixin ----

    private static SalvageMenu of(AbstractContainerScreen<?> s) {
        if (open != null && open.screen == s) return open.off || !Extras.graphics || !Extras.salvageMenu ? null : open;
        if (!Extras.graphics || !Extras.salvageMenu || !(s instanceof ContainerScreen) || !s.getTitle().getString().contains("Salvaging")
                || !snowrain.ui.NicExtras.inRavengard()) return null;
        if (open != null) open.hd.close();
        open = new SalvageMenu(s);
        try {
            Materials.refresh();
            open.scan();
        } catch (LinkageError | RuntimeException e) {
            open.fail("The salvage menu could not start", e);
            return null;
        }
        return open;
    }

    /** True when ours was drawn. */
    public static boolean render(AbstractContainerScreen<?> s, GuiGraphicsExtractor out, int mouseX, int mouseY) {
        SalvageMenu m = of(s);
        if (m == null) return false;
        try {
            m.show(out, mouseX, mouseY);
            return true;
        } catch (LinkageError | RuntimeException e) {
            m.fail("The salvage menu could not be drawn", e);
            return false;
        }
    }

    public static void tick(AbstractContainerScreen<?> s) {
        SalvageMenu m = of(s);
        if (m == null) return;
        try {
            m.step();
        } catch (LinkageError | RuntimeException e) {
            m.fail("The salvage menu stopped", e);
        }
    }

    public static boolean click(AbstractContainerScreen<?> s, MouseButtonEvent e) {
        SalvageMenu m = of(s);
        if (m == null) return false;
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return true;
        try {
            double x = m.x(e.x()), y = m.y(e.y());
            for (Hit hit : List.copyOf(m.hits)) {
                if (!hit.has(x, y)) continue;
                hit.action.run();
                break;
            }
        } catch (LinkageError | RuntimeException ex) {
            m.fail("A click in the salvage menu failed", ex);
        }
        return true;
    }

    public static boolean scroll(AbstractContainerScreen<?> s, double amount) {
        SalvageMenu m = of(s);
        if (m == null) return false;
        m.scroll = Math.clamp(m.scroll - (int) Math.signum(amount), 0, m.maxScroll);
        return true;
    }

    /** Escape and the inventory key stay with the game, which closes the menu. */
    public static boolean key(AbstractContainerScreen<?> s, KeyEvent e) {
        return of(s) != null && !e.isEscape() && !Minecraft.getInstance().options.keyInventory.matches(e);
    }

    /** Swallows drags and releases, which would otherwise reach the hidden slots. */
    public static boolean active(AbstractContainerScreen<?> s) { return of(s) != null; }

    public static void closed(AbstractContainerScreen<?> s) {
        if (open == null || open.screen != s) return;
        open.hd.close();
        open = null;
    }

    private void fail(String what, Throwable e) {
        turnOff();
        if (!logged) LoggerFactory.getLogger("targethealth").error("{}, showing the server's own", what, e);
        logged = true;
    }

    private void turnOff() {
        off = true;
        batch = null;
        hd.close();
    }

    // ---- reading the menu ----

    static String path(ItemStack stack) {
        var model = stack.get(DataComponents.ITEM_MODEL);
        return model != null && model.getNamespace().equals("hypixel_ravengard") ? model.getPath() : "";
    }

    static boolean isButton(Slot slot) {
        return !(slot.container instanceof Inventory) && path(slot.getItem()).equals("ui/menu/button/salvage");
    }

    /** An item of yours, in the box or not. The menu's own buttons and the compass in slot 8 are none. */
    static boolean isItem(Slot slot) {
        return slot.hasItem() && path(slot.getItem()).startsWith("item/")
                && !(slot.container instanceof Inventory && slot.getContainerSlot() == 8);
    }

    static String group(String path) {
        return path.contains("weapons/") || path.contains("shield") ? "Weapons" : path.contains("armor/") ? "Armor" : "Other";
    }

    /** Why an inventory item must not go into the box, or null. slot is the inventory's own number. */
    static String lock(int slot, ItemStack stack, GearRules.Gear gear) {
        if (slot >= 9 && slot <= 12 || slot >= 36) return "Worn";
        if (slot <= 8 && path(stack).contains("weapons/")) return "Main weapon";
        if (RavenData.blocked(stack)) return "Locked in Ravengard Plus";
        if (RavenData.ignored(stack)) return "Ignored in Ravengard Plus";
        if (Extras.keepReforged && star(stack)) return "Reforged";
        if (gear != null && gear.blueprint()) return "Blueprint";
        return path(stack).contains("/trinkets/") ? "Can't be salvaged" : null;
    }

    private static boolean star(ItemStack stack) { return stack.getHoverName().getString().indexOf('\u2B50') >= 0; }

    static Item item(Slot slot) {
        ItemStack stack = slot.getItem();
        boolean in = !(slot.container instanceof Inventory);
        GearRules.Gear gear = GearRules.read(stack);
        String lock = in ? null : lock(slot.getContainerSlot(), stack, gear);
        String name = gear != null ? gear.name() : Hd.clean(stack.getHoverName().getString()).replace("\u2B50", "").strip();
        return new Item(slot.index, stack, in, name, group(path(stack)), gear == null ? null : gear.rarity(), price(stack), star(stack),
                lock, !in && lock == null && gear != null, Materials.gives(stack));
    }

    /** The server's own totals on its salvage button. */
    static Map<String, Integer> totals(ItemStack button) {
        Map<String, Integer> found = new LinkedHashMap<>();
        var lore = button.get(DataComponents.LORE);
        if (lore == null) return found;
        boolean list = false;
        for (var line : lore.lines()) {
            String text = line.getString().replaceAll("\u00A7.", "").strip();
            if (text.equals("You will receive:")) list = true;
            Matcher m = MATERIAL.matcher(text);
            if (list && m.matches()) found.merge(m.group(1), Integer.parseInt(m.group(2).replace(",", "")), Integer::sum);
        }
        return found;
    }

    /** Crowns for the whole stack, 0 while unknown. */
    private static int price(ItemStack stack) {
        if (!FabricLoader.getInstance().isModLoaded("ravengard-plus")) return 0;
        try {
            double one = Plus.crowns(stack);
            return one > 0 && one < 1e7 ? (int) Math.round(one * stack.getCount()) : 0;
        } catch (LinkageError | RuntimeException e) {
            return 0;
        }
    }

    // In a class of its own, so Ravengard Plus is only looked up inside the try above.
    private static final class Plus {
        static double crowns(ItemStack stack) { return com.seniors.ravengardplus.client.item.LoreValueParser.find(stack, "Crown"); }
    }

    /** Reads the slots again when one changed, and once a second for locks and picked materials. */
    private void scan() {
        List<Slot> slots = screen.getMenu().slots;
        boolean same = seen.size() == slots.size() && ++age < 20;
        for (int i = 0; same && i < slots.size(); i++) same = AutoAdd.unchanged(slots.get(i), seen.get(i));
        if (same) return;
        age = 0;
        seen.clear();
        List<Item> found = new ArrayList<>();
        for (Slot slot : slots) {
            seen.add(slot.getItem().copy());
            if (isButton(slot)) totals = totals(slot.getItem());
            else if (isItem(slot)) found.add(item(slot));
        }
        items = found;
        StringBuilder key = new StringBuilder().append(totals);
        for (Item i : items) key.append(i.slot).append(i.name).append(i.stack.getCount()).append(i.rarity).append(i.price).append(i.star).append(i.lock).append(i.gives);
        for (String material : totals.keySet()) key.append(Materials.have(material));
        itemsKey = key.toString();
    }

    private Slot button() {
        for (Slot slot : screen.getMenu().slots) if (isButton(slot)) return slot;
        return null;
    }

    private List<ItemStack> box() { return screen.getMenu().slots.stream().filter(s -> !(s.container instanceof Inventory) && isItem(s)).map(Slot::getItem).toList(); }

    // ---- acting ----

    private void step() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() != screen) return;
        long now = System.nanoTime();
        if (button() != null) buttonSeen = now;
        // An item stuck on the cursor could not be put down in here
        carrying = screen.getMenu().getCarried().isEmpty() ? 0 : carrying + 1;
        if (now - buttonSeen > SECOND || carrying > 40) {
            fail(carrying > 40 ? "An item is held in the salvage menu" : "The salvage menu has no salvage button", null);
            return;
        }
        if (batch != null) {
            // As in AutoAdd: missed ticks run back to back after a lag spike
            if (now - stepped >= 40_000_000) {
                stepped = now;
                batch.tick();
                String text = batch.text();
                say(taking ? text.replace("Adding items", "Taking back").replace("Added", "Took back") : text);
                if (batch.over()) batch = null;
            }
        } else if (note != null && --noteTicks <= 0) {
            note = null;
        }
        scan();
    }

    private void say(String text) {
        note = text;
        noteTicks = 60;
    }

    /** Whether a click may be sent now: this menu is the open one and nothing is on the cursor. */
    private boolean ready(Minecraft mc) {
        AbstractContainerMenu menu = screen.getMenu();
        return mc.player != null && mc.gameMode != null && mc.gui.screen() == screen && mc.player.containerMenu == menu && menu.getCarried().isEmpty();
    }

    private void press(Item item) {
        Minecraft mc = Minecraft.getInstance();
        if (batch != null || !ready(mc)) return;
        Slot slot = screen.getMenu().getSlot(item.slot);
        // What is there now, not what was drawn
        if (!isItem(slot) || !ItemStack.isSameItemSameComponents(slot.getItem(), item.stack)) return;
        String lock = item(slot).lock;
        if (lock != null) {
            say("Kept: " + lock);
            return;
        }
        mc.gameMode.handleContainerInput(screen.getMenu().containerId, slot.index, 0, ContainerInput.QUICK_MOVE, mc.player);
    }

    private void addWanted() {
        if (Materials.WANTED.isEmpty()) say("Pick materials in the finder first");
        else move(false, slot -> {
            Item item = isItem(slot) ? item(slot) : null;
            return item != null && item.bulk && item.wanted();
        }, "Nothing here gives those");
    }

    private void addBlues() {
        Minecraft mc = Minecraft.getInstance();
        String problem = GearRules.problem(mc, GearRules.Mode.SALVAGE);
        if (problem != null) say(problem);
        else move(false, slot -> isItem(slot) && item(slot).bulk && GearRules.eligible(mc, slot, GearRules.Mode.SALVAGE), "No class blues to add");
    }

    private void move(boolean back, Predicate<Slot> pick, String none) {
        Minecraft mc = Minecraft.getInstance();
        if (batch != null || !ready(mc)) return;
        AbstractContainerMenu menu = screen.getMenu();
        List<Slot> slots = new ArrayList<>();
        List<ItemStack> was = new ArrayList<>();
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory == back || !pick.test(slot)) continue;
            slots.add(slot);
            was.add(slot.getItem().copy());
        }
        if (slots.isEmpty()) {
            say(none);
            return;
        }
        int id = menu.containerId;
        taking = back;
        stepped = System.nanoTime();
        batch = new Batch(slots.size(), () -> ready(mc) && screen.getMenu() == menu && menu.containerId == id,
                i -> AutoAdd.unchanged(slots.get(i), was.get(i)) && pick.test(slots.get(i)),
                i -> mc.gameMode.handleContainerInput(id, slots.get(i).index, 0, ContainerInput.QUICK_MOVE, mc.player),
                i -> !ItemStack.isSameItemSameComponents(slots.get(i).getItem(), was.get(i)),
                () -> Extras.autoAddDelay);
    }

    private void salvage() {
        Minecraft mc = Minecraft.getInstance();
        Slot button = button();
        if (batch != null || button == null || !ready(mc)) return;
        List<ItemStack> box = box();
        if (box.isEmpty()) say("Add an item first");
        else if (confirm.press(box, System.nanoTime()))
            mc.gameMode.handleContainerInput(screen.getMenu().containerId, button.index, 0, ContainerInput.PICKUP, mc.player);
    }

    // ---- drawing ----

    private double x(double gui) { return (gui * Minecraft.getInstance().getWindow().getGuiScale() - left) / scale; }
    private double y(double gui) { return (gui * Minecraft.getInstance().getWindow().getGuiScale() - top) / scale; }

    private void show(GuiGraphicsExtractor out, int mouseX, int mouseY) {
        var window = Minecraft.getInstance().getWindow();
        scale = Math.min(window.getWidth() / (double) W, window.getHeight() / (double) H);
        left = Math.round((window.getWidth() - W * scale) / 2);
        top = Math.round((window.getHeight() - H * scale) / 2);
        double mx = x(mouseX), my = y(mouseY);
        int cell = -1, over = -1;
        for (int i = 0; i < cells.size(); i++) if (cells.get(i).has(mx, my)) cell = i;
        for (int i = 0; i < hits.size(); i++) if (hits.get(i).has(mx, my)) over = i;
        armed = confirm.armed(box(), System.nanoTime());
        String key = itemsKey + "|" + cell + "|" + over + "|" + filter + "|" + note + "|" + armed + "|" + scroll + "|" + Materials.WANTED + "|" + scale
                + "|" + Hd.theme().accent() + "|" + (batch != null);
        if (!key.equals(painted)) {
            hd.begin(W, H, scale);
            draw(hd, mx, my);
            hd.end();
            painted = key;
        }
        // Opaque: the server's chest picture is already drawn behind this
        out.fill(0, 0, screen.width, screen.height, Hd.theme().side());
        hd.show(out, (int) left, (int) top);
        out.nextStratum(); // locked items look dark, and the icons are drawn after the picture
        float pixel = 1f / window.getGuiScale();
        var pose = out.pose();
        pose.pushMatrix();
        pose.scale(pixel, pixel);
        pose.translate((float) left, (float) top);
        pose.scale((float) scale, (float) scale);
        for (Hit c : cells) if (c.action != null) out.fill((int) c.x + 12, (int) c.y + 16, (int) c.x + 48, (int) c.y + 52, DARK);
        pose.popMatrix();
    }

    static int rarityColor(String rarity) {
        return rarity == null ? 0xFF6A6A6A : switch (rarity) {
            case "UNCOMMON" -> 0xFF3CC83C;
            case "RARE" -> 0xFF3C82F0;
            case "EPIC" -> 0xFFA83CF0;
            case "LEGENDARY" -> 0xFFF0A030;
            case "MYTHIC" -> 0xFFF050C8;
            default -> 0xFFA0A0A0;
        };
    }

    private static int mix(int a, int b, double part) {
        int c = 0xFF000000;
        for (int s = 0; s < 24; s += 8) c |= (int) Math.round((a >> s & 255) * part + (b >> s & 255) * (1 - part)) << s;
        return c;
    }

    void draw(Hd h, double mx, double my) {
        var t = Hd.theme();
        hits.clear();
        cells.clear();
        h.rect(0, 0, W, H, t.page());
        h.rect(LEFT, 0, W - LEFT, H, t.side());
        h.rect(LEFT, 0, 1, H, t.line());
        h.text("Salvage", 20, 18, 28, true, t.text());
        if (note != null) h.text(Hd.fit(note, 470, 15, true), 146, 29, 15, true, t.accent());
        Hit normal = new Hit(LEFT - 120, 20, 100, 28, this::turnOff);
        hits.add(normal);
        h.right("Normal view", LEFT - 20, 28, 14, false, normal.has(mx, my) ? t.accent() : t.muted());

        double x = 20;
        for (String f : FILTERS) x = button(h, x, 64, f, f.equals(filter), mx, my, () -> { filter = f; scroll = 0; }) - 1;
        x += 13;
        x = button(h, x, 64, "Add wanted", false, mx, my, this::addWanted) + 8;
        x = button(h, x, 64, "Add class blues", false, mx, my, this::addBlues) + 8;
        button(h, x, 64, "Take all back", false, mx, my, () -> move(true, SalvageMenu::isItem, "The box is empty"));

        hover = null;
        grid(h, mx, my);
        look(h);
        side(h, mx, my);
    }

    private double button(Hd h, double x, double y, String text, boolean on, double mx, double my, Runnable action) {
        var t = Hd.theme();
        double w = Hd.width(text, 15, on) + 26;
        Hit hit = new Hit(x, y, w, 36, action);
        hits.add(hit);
        h.rect(x, y, w, 36, on ? t.accent() : hit.has(mx, my) ? t.hover() : t.page());
        h.frame(x, y, w, 36, 1, on ? t.accent() : t.line());
        h.text(text, x + 13, y + 9, 15, on, on ? t.onAccent() : t.text());
        return x + w;
    }

    /** First what is in the inventory, then what is in the box. */
    private void grid(Hd h, double mx, double my) {
        var t = Hd.theme();
        int visible = (GRID_BOTTOM - GRID_TOP) / STEP, row = 0;
        for (boolean in : new boolean[]{false, true}) {
            // The filter never hides what is about to be salvaged
            List<Item> part = items.stream().filter(i -> i.in == in && (in || filter.equals("All") || i.group.equals(filter))).toList();
            if (in && part.isEmpty()) break;
            // The heading takes a row's top strip only when it is not scrolled away
            double y = GRID_TOP + (row - scroll) * STEP + (in ? 26 : 0);
            if (row >= scroll && y + 16 < GRID_BOTTOM) {
                h.text(in ? "In the box" : "Your items", 20, y - 20, 14, true, in ? t.accent() : t.muted());
                if (part.isEmpty()) h.text(filter.equals("All") ? "Nothing left to salvage" : "Nothing of this kind", 20, y + 8, 15, false, t.muted());
            }
            for (int i = 0; i < part.size(); i++) {
                double cy = y + i / COLS * STEP;
                if (row + i / COLS >= scroll && cy + CELL <= GRID_BOTTOM + 2) cell(h, part.get(i), 20 + i % COLS * STEP, cy, mx, my);
            }
            row += Math.max(1, (part.size() + COLS - 1) / COLS);
        }
        maxScroll = Math.max(0, row - visible);
        scroll = Math.min(scroll, maxScroll);
        if (maxScroll > 0) {
            double track = GRID_BOTTOM - GRID_TOP, bar = track * visible / (visible + maxScroll);
            h.rect(LEFT - 12, GRID_TOP, 3, track, t.line());
            h.rect(LEFT - 12, GRID_TOP + (track - bar) * scroll / maxScroll, 3, bar, t.accent());
        }
    }

    private void cell(Hd h, Item item, double x, double y, double mx, double my) {
        var t = Hd.theme();
        // For cells the action only says that the item is locked
        Hit cell = new Hit(x, y, CELL, CELL, item.lock == null ? null : () -> { });
        cells.add(cell);
        hits.add(new Hit(x, y, CELL, CELL, () -> press(item)));
        boolean at = cell.has(mx, my);
        if (at) hover = item;
        int rarity = rarityColor(item.rarity);
        h.rect(x, y, CELL, CELL, item.in ? mix(t.accent(), t.side(), 0.3) : at ? t.hover() : t.side());
        h.frame(x, y, CELL, CELL, item.in ? 2 : 1, at ? t.text() : item.in ? t.accent() : t.line());
        h.rect(x, y + CELL - 4, CELL, 4, rarity);
        h.icons.add(new Hd.Icon(item.stack, x + 13, y + 17, 34));
        if (item.price > 0) h.text(String.valueOf(item.price), x + 5, y + 4, 12, true, 0xFFFFD24A);
        if (item.star) star(h, x + CELL - 11, y + 10);
        else if (item.stack.getCount() > 1) h.right("x" + item.stack.getCount(), x + CELL - 5, y + 4, 12, true, t.text());
        if (item.lock != null) {
            h.frame(x + CELL - 12, y + CELL - 19, 7, 7, 1.5, t.muted());
            h.rect(x + CELL - 13.5, y + CELL - 14, 10, 8, t.muted());
        } else if (item.wanted()) {
            h.poly(t.accent(), x + CELL - 2, y + CELL - 18, x + CELL - 2, y + CELL - 4, x + CELL - 14, y + CELL - 4);
        }
    }

    private static void star(Hd h, double x, double y) {
        double[] p = new double[20];
        for (int i = 0; i < 10; i++) {
            double r = i % 2 == 0 ? 6 : 2.6, a = -Math.PI / 2 + i * Math.PI / 5;
            p[i * 2] = x + Math.cos(a) * r;
            p[i * 2 + 1] = y + Math.sin(a) * r;
        }
        h.poly(0xFFFFD24A, p);
    }

    /** The item under the mouse. */
    private void look(Hd h) {
        var t = Hd.theme();
        h.rect(20, 646, LEFT - 40, 1, t.line());
        if (hover == null) {
            h.text("Point at an item to see what it gives. Click it to put it in the box or take it back.", 20, 662, 15, false, t.muted());
            h.text("A marked corner means it gives a material you picked in the finder.", 20, 684, 15, false, t.muted());
            return;
        }
        String name = Hd.fit(hover.name, 420, 18, true);
        h.text(name, 20, 658, 18, true, t.text());
        String state = hover.lock != null ? "Kept: " + hover.lock : hover.in ? "In the box" : null;
        if (state != null) h.text(state, 32 + Hd.width(name, 18, true), 661, 14, true, t.accent());
        String rarity = hover.rarity == null ? "" : hover.rarity.charAt(0) + hover.rarity.substring(1).toLowerCase(Locale.ROOT);
        String price = hover.price > 0 ? "sells for " + hover.price + " crowns" : "";
        h.text(rarity, 20, 684, 14, true, rarityColor(hover.rarity));
        h.text(price, rarity.isEmpty() ? 20 : 30 + Hd.width(rarity, 14, true), 684, 14, false, t.muted());
        if (hover.gives.isEmpty()) h.text("What it gives isn't known yet", 20, 712, 15, false, t.muted());
        double x = 20, y = 710;
        for (var e : hover.gives.entrySet()) {
            boolean hot = Materials.WANTED.contains(e.getKey());
            String text = e.getValue() > 0 ? e.getValue() + " " + e.getKey() : e.getKey();
            double w = 24 + Hd.width(text, 15, hot);
            if (x + w > LEFT - 20) {
                x = 20;
                y += 23;
            }
            material(h, e.getKey(), x, y - 1, 18);
            h.text(text, x + 24, y, 15, hot, hot ? t.accent() : t.text());
            x += w + 18;
        }
    }

    private static void material(Hd h, String name, double x, double y, double size) {
        ItemStack icon = Materials.icon(name);
        if (icon.isEmpty()) h.frame(x + 2, y + 2, size - 4, size - 4, 1.5, Hd.theme().muted());
        else h.icons.add(new Hd.Icon(icon, x, y, size));
    }

    private void side(Hd h, double mx, double my) {
        var t = Hd.theme();
        double x = LEFT + 20, right = W - 20;
        List<Item> box = items.stream().filter(Item::in).toList();
        h.text("You get", x, 18, 28, true, t.text());
        // The button's list can lag behind an emptied box
        List<String> names = new ArrayList<>(box.isEmpty() ? List.of() : totals.keySet());
        names.sort((a, b) -> Boolean.compare(Materials.WANTED.contains(b), Materials.WANTED.contains(a)));
        if (names.isEmpty()) h.text(box.isEmpty() ? "Add items to see the materials." : "The server lists no materials yet.", x, 68, 15, false, t.muted());
        else h.right("have \u2192 after", right, 30, 14, false, t.muted());
        double y = 64;
        int rows = names.size() > 13 ? 12 : names.size();
        for (String name : names.subList(0, rows)) {
            boolean hot = Materials.WANTED.contains(name);
            int gain = totals.get(name), have = Materials.have(name);
            h.rect(x, y, right - x, 1, t.line());
            material(h, name, x, y + 8, 26);
            String after = have + " \u2192 " + (have + gain);
            h.right(after, right, y + 12, 16, false, t.muted());
            double end = right - Math.max(96, Hd.width(after, 16, false) + 16);
            h.right("+" + gain, end, y + 10, 19, true, hot ? t.accent() : t.text());
            h.text(Hd.fit(name, end - x - 40 - Hd.width("+" + gain, 19, true) - 10, 16, hot), x + 38, y + 12, 16, hot, hot ? t.accent() : t.text());
            y += 42;
        }
        if (rows < names.size()) h.text("and " + (names.size() - rows) + " more", x, y + 10, 15, false, t.muted());

        int count = box.stream().mapToInt(i -> i.stack.getCount()).sum(), crowns = box.stream().mapToInt(Item::price).sum();
        h.text("Items in the box", x, 632, 15, false, t.muted());
        h.right(String.valueOf(count), right, 632, 15, true, t.text());
        if (crowns > 0) {
            h.text("Selling them instead", x, 658, 15, false, t.muted());
            h.right(crowns + " crowns", right, 658, 15, true, t.text());
        }
        Hit go = new Hit(x, 690, right - x, 50, this::salvage);
        hits.add(go);
        boolean usable = count > 0 && batch == null;
        int fill = !usable ? t.hover() : armed ? 0xFFE5484D : go.has(mx, my) ? mix(0xFFFFFFFF, t.accent(), 0.15) : t.accent();
        h.rect(x, 690, right - x, 50, fill);
        h.center(armed && usable ? "Click again to salvage" : count == 0 ? "Salvage" : "Salvage " + count + (count == 1 ? " item" : " items"),
                (x + right) / 2, 705, 18, true, !usable ? t.muted() : armed ? 0xFFFFFFFF : t.onAccent());
    }
}
