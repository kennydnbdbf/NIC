package dev.targethealth.client.rg;

import net.minecraft.network.chat.Component;

/** The text above the player list on the tab screen. Ravengard draws the full map in it. */
public final class TabScreen {
    /** Set by TabHeaderMixin. Null until the server sends one. */
    public static Component header;

    private TabScreen() { }
}
