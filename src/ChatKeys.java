package snowrain.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/** Unbound by default. A key must be released in gameplay before it can fire. */
public final class ChatKeys {
    public static final int[] keys = new int[3];
    public static final String[] messages = {"/stats", "", ""};
    private static final int[] armed = new int[3];

    private ChatKeys() {}

    public static boolean validText(String text) {
        return text != null && !text.isBlank() && text.length() <= 256
            && !text.strip().equals("/")
            && text.codePoints().noneMatch(c -> c == 167 || Character.isISOControl(c)
                || c == 0x2028 || c == 0x2029 || (c >= 0xd800 && c <= 0xdfff));
    }

    public static void tick(Minecraft client, boolean changedSession) {
        var connection = client.getConnection();
        boolean playing = !changedSession && connection != null && client.player != null
            && client.level != null && client.isWindowActive() && !client.isPaused()
            && client.gui.screen() == null && client.gui.overlay() == null;
        int selected = -1;
        for (int i = 0; i < keys.length; i++) {
            int key = keys[i];
            if (!playing || !Prefs.valid(key) || key == Prefs.menuKey || key == Prefs.espKey) {
                armed[i] = 0;
            } else if (!InputConstants.isKeyDown(key)) {
                armed[i] = key;
            } else {
                if (armed[i] == key && selected < 0) selected = i;
                armed[i] = 0;
            }
        }
        if (selected < 0 || !validText(messages[selected])) return;
        String text = messages[selected].strip();
        if (text.startsWith("/")) connection.sendCommand(text.substring(1));
        else connection.sendChat(text);
    }
}
