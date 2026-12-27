package dev.targethealth.client.hud;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Remembers the level of every class a player has been seen on. The server only ever shows the current one. */
public final class ClassLevels implements ClientModInitializer {
    private static final Map<String, String> SHORT = Map.of("assassin", "Asn", "knight", "Kni", "hunter", "Hun",
            "warrior", "War", "sorcerer", "Sor", "shaman", "Sha");
    private static final Pattern CHAT = Pattern.compile("^([^:]*)\\b(\\w{1,16}) (\\d{1,3}): ");
    private static final Pattern OLD_LOG = Pattern.compile("chat-level OK name=(\\w{1,16}) level=(\\d{1,3}) class=(\\w+)");

    private static final Map<String, Map<String, Integer>> KNOWN = new TreeMap<>();
    private static Path file;
    private static boolean changed;
    private static int ticks;

    @Override
    public void onInitializeClient() {
        Path config = FabricLoader.getInstance().getConfigDir();
        load(config.resolve("targethealth-classlevels.json"), config.resolve("ravenutils-chat.log"));
        LoggerFactory.getLogger("targethealth").info("Class levels known for {} players", KNOWN.size());
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) chat(message.getString()); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (++ticks % 200 == 0) save(); });
    }

    static void load(Path saved, Path ravenutilsLog) {
        file = saved;
        KNOWN.clear();
        if (Files.exists(saved)) try {
            Map<String, Map<String, Integer>> old = new Gson().fromJson(Files.readString(saved),
                    new TypeToken<Map<String, Map<String, Integer>>>() { }.getType());
            if (old != null) old.forEach((name, levels) -> levels.forEach((c, level) -> seen(name, c, level)));
        } catch (IOException | JsonParseException e) {
            LoggerFactory.getLogger("targethealth").warn("Could not read saved class levels", e);
        }
        // RavenUtils already logged levels from chat, so past games count too.
        if (Files.exists(ravenutilsLog)) try {
            Matcher m = OLD_LOG.matcher(new String(Files.readAllBytes(ravenutilsLog), StandardCharsets.UTF_8));
            while (m.find()) seen(m.group(1), m.group(3), Integer.parseInt(m.group(2)));
        } catch (IOException e) {
            LoggerFactory.getLogger("targethealth").warn("Could not read RavenUtils chat levels", e);
        }
    }

    /** Levels never go down, so the highest one seen is the newest. */
    public static void seen(String name, String playerClass, Integer level) {
        String c = playerClass.toLowerCase(Locale.ROOT);
        if (level == null || level <= 0 || !SHORT.containsKey(c)) return;
        Map<String, Integer> levels = KNOWN.computeIfAbsent(name.toLowerCase(Locale.ROOT), n -> new TreeMap<>());
        if (levels.getOrDefault(c, 0) >= level) return;
        levels.put(c, level);
        changed = true;
    }

    public static Integer level(String name, String playerClass) {
        return KNOWN.getOrDefault(name.toLowerCase(Locale.ROOT), Map.of()).get(playerClass.toLowerCase(Locale.ROOT));
    }

    /** "Asn 21 Sor 4" for the classes they are not playing now, highest first. Empty if none are known. */
    public static String others(String name, String playerClass) {
        StringBuilder out = new StringBuilder();
        KNOWN.getOrDefault(name.toLowerCase(Locale.ROOT), Map.of()).entrySet().stream()
                .filter(e -> !e.getKey().equalsIgnoreCase(playerClass))
                .sorted((a, b) -> b.getValue() - a.getValue())
                .forEach(e -> out.append(out.isEmpty() ? "" : " ").append(SHORT.get(e.getKey())).append(' ').append(e.getValue()));
        return out.toString();
    }

    /** Ravengard chat reads "(class icon) [RANK] Name 15: text". */
    static void chat(String text) {
        Matcher m = CHAT.matcher(text.replaceAll("\u00a7.", ""));
        if (!m.find()) return;
        for (char c : m.group(1).toCharArray()) {
            String playerClass = classOf(c);
            if (playerClass != null) { seen(m.group(2), playerClass, Integer.parseInt(m.group(3))); return; }
        }
    }

    private static String classOf(char c) {
        return switch (c) {
            case '\uE200', '\uE225' -> "assassin";
            case '\uE210', '\uE226' -> "knight";
            case '\uE221', '\uE227' -> "hunter";
            case '\uE21E', '\uE228' -> "warrior";
            case '\uF23D', '\uE229' -> "sorcerer";
            case '\uF27A', '\uE22A' -> "shaman";
            default -> null;
        };
    }

    static void save() {
        if (!changed) return;
        changed = false;
        try {
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, new Gson().toJson(KNOWN));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LoggerFactory.getLogger("targethealth").error("Could not save class levels", e);
        }
    }
}
