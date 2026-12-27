package dev.targethealth.client.gear;

import dev.targethealth.client.Extras;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** Buttons that move eligible items into the salvage or sell box. Confirming the box is always left to the player. */
public final class AutoAdd implements ClientModInitializer {
    private static final int RESULT_TICKS = 60;
    private static final List<String> LABELS = List.of("Auto-add Class Blues", "Auto-add Sell Items",
            "Adding items\u2026 88/88", "Put down the held item first");

    private AbstractContainerScreen<?> screen; // the one the state below belongs to
    private Button button;
    private Batch batch;
    private String note, problem;
    private int noteTicks;
    private long stepped; // nanoTime of the last batch step

    @Override
    public void onInitializeClient() {
        RavenData.init();
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> RavenData.onMessage(message.getString()));
        ClientReceiveMessageEvents.GAME_CANCELED.register((message, overlay) -> RavenData.onMessage(message.getString()));
        ScreenEvents.AFTER_INIT.register((mc, opened, w, h) -> {
            if (!(opened instanceof AbstractContainerScreen<?> s)) return;
            if (s != screen) reset(s); // a resize inits the same screen again and must not end the batch
            button = new AddButton(w, b -> guarded(mc, () -> press(mc)));
            Screens.getWidgets(s).add(button);
            guarded(mc, () -> refresh(mc));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> guarded(mc, () -> tick(mc)));
    }

    private void reset(AbstractContainerScreen<?> to) {
        screen = to;
        button = null;
        batch = null;
        note = null;
    }

    private void guarded(Minecraft mc, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            if (button != null) button.visible = false;
            reset(null);
            LoggerFactory.getLogger("targethealth").error("Auto-add stopped", e);
        }
    }

    /** Which box the menu has. The sell button item only arrives after the screen has opened. */
    static GearRules.Mode detect(String title, List<Slot> slots) {
        if (title.contains("Salvaging")) return GearRules.Mode.SALVAGE;
        for (Slot slot : slots)
            if (!(slot.container instanceof Inventory) && slot.hasItem()
                    && slot.getItem().getHoverName().getString().endsWith("Sell Items")) return GearRules.Mode.SELL;
        return null;
    }

    private static GearRules.Mode mode(AbstractContainerScreen<?> s) {
        return snowrain.ui.NicExtras.inRavengard() ? detect(s.getTitle().getString(), s.getMenu().slots) : null;
    }

    private void tick(Minecraft mc) {
        if (screen == null) return;
        if (mc.gui.screen() != screen) {
            reset(null);
            return;
        }
        if (batch != null) {
            // After a lag spike the missed ticks run back to back, which would squeeze the delay to nothing
            long now = System.nanoTime();
            if (now - stepped < 40_000_000) return;
            stepped = now;
            batch.tick();
            if (batch.over()) {
                say(batch.text() + (problem == null ? "" : " (" + problem + ")"));
                batch = null;
            }
        } else if (note != null && --noteTicks <= 0) {
            note = null;
        }
        refresh(mc);
    }

    private void say(String text) {
        note = text;
        noteTicks = RESULT_TICKS;
    }

    private void refresh(Minecraft mc) {
        GearRules.Mode mode = mode(screen);
        button.visible = mode != null && Extras.graphics && Extras.addButtons;
        if (!button.visible) return;
        button.active = batch == null;
        String text = batch != null ? batch.text() : note != null ? note : LABELS.get(mode == GearRules.Mode.SALVAGE ? 0 : 1);
        int width = mc.font.width(text);
        for (String label : LABELS) width = Math.max(width, mc.font.width(label));
        button.setMessage(Component.literal(text));
        button.setWidth(Math.min(width + 12, screen.width - 8));
        button.setX((screen.width - button.getWidth()) / 2);
    }

    private void press(Minecraft mc) {
        if (batch != null || screen == null || mc.gui.screen() != screen || mc.player == null) return;
        AbstractContainerScreen<?> s = screen;
        AbstractContainerMenu menu = s.getMenu();
        GearRules.Mode mode = mode(s);
        if (mode == null || mc.player.containerMenu != menu) return;
        problem = GearRules.problem(mc, mode);
        stepped = System.nanoTime(); // its zero is arbitrary, so it needs a real start
        if (!menu.getCarried().isEmpty()) {
            say(LABELS.get(3));
        } else if (problem != null && mode == GearRules.Mode.SALVAGE) {
            say(problem);
        } else {
            List<Slot> slots = new ArrayList<>();
            List<ItemStack> items = new ArrayList<>();
            for (Slot slot : menu.slots) {
                if (!(slot.container instanceof Inventory) || !slot.hasItem() || !GearRules.eligible(mc, slot, mode)) continue;
                slots.add(slot);
                items.add(slot.getItem().copy());
            }
            int id = menu.containerId;
            if (slots.isEmpty()) say("Nothing to add" + (problem == null ? "" : " (" + problem + ")"));
            else batch = new Batch(slots.size(),
                    () -> mc.gui.screen() == s && mc.player != null && mc.gameMode != null && s.getMenu() == menu
                            && mc.player.containerMenu == menu && menu.containerId == id && menu.getCarried().isEmpty()
                            && mode(s) == mode,
                    i -> unchanged(slots.get(i), items.get(i)) && GearRules.eligible(mc, slots.get(i), mode),
                    // Shift-click: unlike a plain click it can never leave the item on the cursor.
                    i -> mc.gameMode.handleContainerInput(id, slots.get(i).index, 0, ContainerInput.QUICK_MOVE, mc.player),
                    i -> !ItemStack.isSameItemSameComponents(slots.get(i).getItem(), items.get(i)),
                    () -> Extras.autoAddDelay);
        }
        refresh(mc);
    }

    static boolean unchanged(Slot slot, ItemStack was) {
        return slot.getItem().getCount() == was.getCount() && ItemStack.isSameItemSameComponents(slot.getItem(), was);
    }

    /** Mouse only. With keyboard focus, space or enter would press it again. */
    private static final class AddButton extends Button {
        AddButton(int screenWidth, OnPress press) {
            super(screenWidth / 2, 6, DEFAULT_WIDTH, DEFAULT_HEIGHT, Component.empty(), press, DEFAULT_NARRATION);
        }

        @Override
        public boolean shouldTakeFocusAfterInteraction() {
            return false;
        }

        @Override
        public ComponentPath nextFocusPath(FocusNavigationEvent event) {
            return null;
        }

        @Override
        protected void extractContents(net.minecraft.client.gui.GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            extractDefaultSprite(g);
            extractDefaultLabel(g.textRendererForWidget(this, net.minecraft.client.gui.GuiGraphicsExtractor.HoveredTextEffects.NONE));
        }
    }
}
