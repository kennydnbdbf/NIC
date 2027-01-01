package snowrain.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/** Unbound by default. A key must be released in gameplay before it can fire. */
public final class ChatKeys {
    public static final int MAX = 15;
    public static int count = 1;
    public static final int[] keys = new int[MAX];
    public static final String[] messages = new String[MAX];
    private static final int[] armed = new int[MAX];
    static { java.util.Arrays.fill(messages, ""); messages[0] = "/stats"; }

    static void loadSlots(java.util.Properties p) {
        count = Alerts.number(p, "commands.count", 1, 1, MAX);
        java.util.Arrays.fill(keys, 0);
        java.util.Arrays.fill(armed, 0);
        for (int i = 0; i < MAX; i++) {
            String msg = p.getProperty("msg." + i, i == 0 ? "/stats" : "");
            messages[i] = validText(msg) ? msg : "";
            // Older configs always wrote three slots, including unused ones.
            if (!messages[i].isBlank()) count = Math.max(count, i + 1);
        }
    }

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
        for (int i = 0; i < count; i++) {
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
