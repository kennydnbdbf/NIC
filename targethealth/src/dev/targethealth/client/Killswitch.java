package dev.targethealth.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** One key that turns the chosen features off, and back on when pressed again. Their own switches are left as they were. */
public final class Killswitch implements ClientModInitializer {
    private boolean held;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean down = Extras.killKey != 0 && mc.isWindowActive() && InputConstants.isKeyDown(Extras.killKey);
            if (down && !held && mc.player != null && mc.gui.screen() == null) toggle();
            held = down;
        });
    }

    public static void toggle() {
        Extras.killed = !Extras.killed;
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(snowrain.ui.RavenWidget.KILL.mark(Component.literal(Extras.killed ? "Killswitch on" : "Killswitch off, features back")));
    }
}
