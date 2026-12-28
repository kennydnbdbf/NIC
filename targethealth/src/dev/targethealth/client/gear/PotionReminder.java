package dev.targethealth.client.gear;

import dev.targethealth.client.Extras;
import dev.targethealth.client.rg.HudStyle;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** Warns while you queue for a dungeon with fewer than 3 healing potions in the hotbar. */
public final class PotionReminder implements ClientModInitializer, HudElement {
    static final int WANTED = 3;
    private static final int RED = 0xFFFF5555, YELLOW = 0xFFFFD24A;
    private static final long TIMEOUT = 3000, SAME_QUEUE = 5000; // milliseconds
    /** Lobby moves say "In Queue: Ravengard Hub", which is not a dungeon. */
    private static final Pattern QUEUE = Pattern.compile(
            "\\P{L}*In Queue: (?:Prototype )?Ravengard Dungeon [\\p{L} ]+ - (\\d+):(\\d\\d)\\P{L}*");
    private static final Set<Identifier> HEALING = Set.of(
            Identifier.fromNamespaceAndPath("hypixel_ravengard", "item/consumables/potions/health"),
            Identifier.fromNamespaceAndPath("hypixel_ravengard", "item/consumables/potions/health_greyed"));

    private boolean queued, sounded;
    private long seen, started;
    private Object level;
    private String text; // null while there is nothing to show
    private int color;

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> onMessage(message.getString(), now()));
        ClientReceiveMessageEvents.GAME_CANCELED.register((message, overlay) -> onMessage(message.getString(), now()));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR,
                Identifier.fromNamespaceAndPath("targethealth", "potion_reminder"), this);
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }

    /** Seconds spent in the dungeon queue, or -1 if this is not the queue line. */
    static int queueSeconds(String message) {
        Matcher line = QUEUE.matcher(message.replaceAll("§.", ""));
        return line.matches() ? Integer.parseInt(line.group(1)) * 60 + Integer.parseInt(line.group(2)) : -1;
    }

    void onMessage(String message, long now) {
        int seconds = queueSeconds(message);
        if (seconds < 0) return;
        // The line's own clock tells a new queue from the same one after a lag spike or lobby change.
        long start = now - seconds * 1000L;
        if (Math.abs(start - started) > SAME_QUEUE) sounded = false;
        started = start;
        seen = now;
        queued = true;
    }

    boolean inQueue(long now) {
        return queued && now - seen <= TIMEOUT;
    }

    void leave() {
        queued = false;
    }

    /** True once per queue. */
    boolean takeSound() {
        boolean first = !sounded;
        sounded = true;
        return first;
    }

    /** Healing potions in the hotbar, which is the first 9 slots of the inventory. */
    static int count(List<ItemStack> inventory) {
        int count = 0;
        for (ItemStack stack : inventory.subList(0, Math.min(9, inventory.size()))) {
            Identifier model = stack.get(DataComponents.ITEM_MODEL);
            if (model != null && HEALING.contains(model)) count += stack.getCount();
        }
        return count;
    }

    /** Null with enough potions. */
    static String text(int count) {
        return count >= WANTED ? null : "Healing potions: " + count + "/" + WANTED + " — restock your hotbar!";
    }

    private void tick(Minecraft mc) {
        if (mc.level != level) {
            level = mc.level;
            leave();
        }
        text = null;
        if (!Extras.potionReminder || mc.player == null || !inQueue(now())) return;
        int count = count(mc.player.getInventory().getNonEquipmentItems());
        text = text(count);
        color = count == 0 ? RED : YELLOW;
        if (text != null && !mc.gui.hud.isHidden() && takeSound()) {
            mc.player.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5F, 1);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!Extras.graphics || text == null || !Extras.potionReminder || mc.level != level || mc.gui.hud.isHidden()) return;
        int width = mc.font.width(text), x = (g.guiWidth() - width) / 2;
        int y = g.guiHeight() * 3 / 10; // vanilla stops stacking boss bars at a third, but one to three end above this
        snowrain.ui.RavenWidget.POTION.begin(g,x-8,y-8,width+16,mc.font.lineHeight+16);
        try {
            HudStyle.frame(g, x, y, width, mc.font.lineHeight);
            g.text(mc.font, text, x, y + 1, color, true);
        } finally { g.pose().popMatrix(); }
    }
}
