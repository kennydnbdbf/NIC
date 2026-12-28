package dev.targethealth.client.gear;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.targethealth.client.Extras;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/** Asks the party for materials, and shows how many you have when someone else in it asks. It never answers in chat. */
public final class PartyRequest implements ClientModInitializer {
    private static final int MAX = 200, KINDS = 8, COOLDOWN = 3000, COLOR = 0x7FD4FF;
    private static final String NAME = "\\p{L}[\\p{L}\\p{N}'’.&() -]{0,39}";
    private static final Pattern MATERIAL = Pattern.compile(NAME), PART = Pattern.compile("(\\d{1,4})\\h*x\\h*(" + NAME + ")");
    // The line must start with the channel, which public, guild and private chat never do.
    private static final Pattern LINE = Pattern.compile("[^\\p{L}\\p{N}<>:\\[\\]]*Party\\h*>(?:[^:>\\v]{0,60}[^A-Za-z0-9_:>\\v])?([A-Za-z0-9_]{1,16})[^A-Za-z0-9_:>\\v]{0,12}:\\h*\\[NIC]\\h+Need\\h+([^\\v]+)");

    record Request(String player, Map<String, Integer> needs) { }

    private static long sentAt = now() - COOLDOWN, shownAt = now() - 1000;
    private static String sent = "";

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) receive(message.getString()); });
        ClientReceiveMessageEvents.GAME_CANCELED.register((message, overlay) -> { if (!overlay) receive(message.getString()); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) -> dispatcher.register(ClientCommands.literal("needmat")
                .then(ClientCommands.argument("amount", IntegerArgumentType.integer(1, 9999))
                        .then(ClientCommands.argument("material", StringArgumentType.greedyString())
                                .suggests((c, builder) -> SharedSuggestionProvider.suggest(Materials.names(), builder))
                                .executes(c -> {
                                    String typed = StringArgumentType.getString(c, "material").strip();
                                    String material = Materials.names().stream().filter(typed::equalsIgnoreCase).findFirst().orElse(typed);
                                    Map<String, Integer> needs = Map.of(material, IntegerArgumentType.getInteger(c, "amount"));
                                    String problem = problem(needs);
                                    if (problem != null) c.getSource().sendError(Component.literal(problem));
                                    else send(needs);
                                    return problem == null ? 1 : 0;
                                })))));
    }

    /** The message, or null when it can't be sent as one. */
    public static String build(Map<String, Integer> needs) {
        if (needs.isEmpty() || needs.size() > KINDS) return null;
        for (var e : needs.entrySet()) if (e.getValue() < 1 || e.getValue() > 9999 || !MATERIAL.matcher(e.getKey()).matches()) return null;
        String text = "[NIC] Need " + needs.entrySet().stream().map(e -> e.getValue() + "x " + e.getKey()).collect(Collectors.joining(", "));
        return text.length() > MAX ? null : text;
    }

    /** Why these can't be asked for right now, null when they can. */
    public static String problem(Map<String, Integer> needs) {
        if (needs.isEmpty()) return "Pick a material first";
        if (build(needs) == null) return needs.size() > 1 ? "Too many for one message" : "That isn't a material name";
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getConnection() == null) return "Join a server first";
        long wait = COOLDOWN - (now() - sentAt);
        return wait > 0 ? "Wait " + (wait + 999) / 1000 + " s" : null;
    }

    /** One party message. Only call this for a click or a command of the player. */
    public static void send(Map<String, Integer> needs) {
        if (problem(needs) != null) return;
        sentAt = now();
        sent = build(needs);
        Minecraft.getInstance().getConnection().sendCommand("pc " + sent);
    }

    /** Null for anything that isn't a well formed request in party chat. */
    static Request parse(String raw) {
        if (raw.length() > 400) return null;
        Matcher line = LINE.matcher(raw.replaceAll("§.", "").strip());
        if (!line.matches()) return null;
        Map<String, Integer> needs = new LinkedHashMap<>();
        for (String part : line.group(2).strip().split("\\h*,\\h*", -1)) {
            Matcher m = PART.matcher(part);
            if (!m.matches()) return null;
            int amount = Integer.parseInt(m.group(1));
            if (amount < 1 || needs.put(m.group(2).strip(), amount) != null || needs.size() > KINDS) return null;
        }
        return new Request(line.group(1), needs);
    }

    static String answer(String player, String material, int amount, int have) {
        return "[Party] " + player + " needs " + amount + "x " + material + ". You have " + (have == 0 ? "none" : have) + ".";
    }

    /** Your own message comes back too. The text is compared as well, because a nickname hides who sent it. */
    static boolean own(Request r, String me, long now) {
        return r.player.equalsIgnoreCase(me) || now - sentAt < 5000 && r.needs.equals(parse("Party > x: " + sent) instanceof Request s ? s.needs : null);
    }

    private static void receive(String raw) {
        Minecraft mc = Minecraft.getInstance();
        if (!Extras.partyRequests || mc.player == null || !raw.contains("[NIC]")) return;
        Request r = parse(raw);
        long now = now();
        if (r == null || own(r, mc.getUser().getName(), now) || now - shownAt < 1000) return;
        shownAt = now;
        r.needs.forEach((material, amount) -> mc.player.sendSystemMessage(Component.literal(answer(r.player, material, amount, Materials.have(material))).withColor(COLOR)));
        if (Extras.graphics && Extras.partyTitle) {
            var first = r.needs.entrySet().iterator().next();
            int have = Materials.have(first.getKey());
            mc.gui.hud.setTimes(3, 50, 10);
            mc.gui.hud.setSubtitle(Component.literal(first.getValue() + "x " + first.getKey() + ", you have " + (have == 0 ? "none" : have)
                    + (r.needs.size() > 1 ? " (+" + (r.needs.size() - 1) + " more in chat)" : "")));
            mc.gui.hud.setTitle(snowrain.ui.RavenWidget.REQUEST.mark(Component.literal(r.player + " needs").withColor(COLOR)));
        }
    }

    private static long now() { return System.nanoTime() / 1_000_000; }
}
