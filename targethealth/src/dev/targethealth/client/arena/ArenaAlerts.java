package dev.targethealth.client.arena;

import dev.targethealth.client.Extras;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Title, sound and chat warning when enemies join a miniboss fight or are around its portal. */
public final class ArenaAlerts implements ClientModInitializer, HudElement {
    private static final Logger LOGGER = LoggerFactory.getLogger("targethealth");
    private static final Pattern ARENA = Pattern.compile("You have (entered|returned from) the .+ miniboss arena!");
    private static final Pattern DEATH = Pattern.compile("(\\w{1,16}) was defeated by .+");
    private static final int RED = 0xFF5555;

    private final ArenaWatch watch = new ArenaWatch();
    private static boolean enabled;
    private int ticks, jumpTick = -1000, enteredTick = -1000;
    private Vec3 last, beforeJump;
    private Object level;

    @Override
    public void onInitializeClient() {
        enabled = !Files.exists(offFile());
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR,
                Identifier.fromNamespaceAndPath("targethealth", "outside_risk"), this);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) chat(message.getString()); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
                ClientCommands.literal("arenaalert")
                        .executes(c -> {
                            toggle();
                            c.getSource().sendFeedback(Component.literal("Arena alerts " + (enabled ? "on" : "off")));
                            return 1;
                        })
                        .then(ClientCommands.literal("test").executes(c -> {
                            test();
                            return 1;
                        }))));
    }

public static boolean enabled() { return enabled; }

public static void toggle() {
    enabled = !enabled;
    try {
        if (enabled) Files.deleteIfExists(offFile());
        else Files.writeString(offFile(), "");
    } catch (IOException e) {
        LOGGER.error("Could not save arena alert setting", e);
    }
}

public static void test() {
    display(List.of(new ArenaWatch.Alert("ENEMY JOINED", "This is a test")));
}

private static Path offFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("targethealth-arenaalert.off");
    }

    private void tick(Minecraft mc) {
        ticks++;
        LocalPlayer self = mc.player;
        if (self == null || mc.level == null) return;
        if (mc.level != level) {
            level = mc.level;
            if (ticks - enteredTick > 40) watch.reset(); // a new server, not the arena itself loading
        }
        Vec3 now = self.position();
        if (last != null && last.distanceToSqr(now) > 16 * 16) { beforeJump = last; jumpTick = ticks; }
        last = now;
        if (ticks % 5 != 0) return;

        List<ArenaWatch.Seen> enemies = new ArrayList<>();
        for (Player p : mc.level.players()) {
            if (p == self || p.getUUID().version() != 4 || p.isSpectator() || !p.isAlive() || friend(self, p)) continue;
            enemies.add(new ArenaWatch.Seen(p.getUUID(), p.getScoreboardName(), p.getX(), p.getZ()));
        }
        show(watch.update(ticks, enemies, now.x, now.z));
    }

    /** Ravengard makes teammates glow. A shared scoreboard team only counts if it is no bigger than a trio. */
    public static boolean friend(LocalPlayer self, Player p) {
        if (p.isCurrentlyGlowing()) return true;
        var team = self.getTeam();
        return team != null && team.getPlayers().size() <= 3 && self.isAlliedTo(p);
    }

    private void chat(String text) {
        if (text.contains("Successfully queued for Ravengard")) { watch.reset(); return; }
        Matcher death = DEATH.matcher(text.trim());
        if (death.matches()) { watch.died(death.group(1)); return; }
        Matcher m = ARENA.matcher(text.trim());
        if (!m.matches() || last == null) return;
        if (m.group(1).equals("entered")) {
            enteredTick = ticks;
            // The message can arrive just before or just after the teleport.
            Vec3 door = ticks - jumpTick <= 40 ? beforeJump : last;
            show(watch.entered(ticks, door.x, door.z));
        } else {
            watch.returned(ticks);
        }
    }

    /** Panel on the left during a miniboss fight. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!enabled || !Extras.arenaPanel || Extras.hidden(Extras.killArena) || !watch.inArena() || mc.player == null) return;
        List<String> risks = watch.outsideRisk(ticks);
        List<String> lines = new ArrayList<>();
        lines.add(risks.isEmpty() ? "Outside risk: nobody seen" : "Outside risk (last seen):");
        lines.addAll(risks.subList(0, Math.min(5, risks.size())));
        if (risks.size() > 5) lines.add("+" + (risks.size() - 5) + " more");
        int width = 0;
        for (String line : lines) width = Math.max(width, mc.font.width(line));
        int x = Math.max(6, Math.min(snowrain.ui.NicExtras.leftEdge(mc, g.guiWidth()), g.guiWidth() - width - 6)), y = g.guiHeight() / 3;
        snowrain.ui.RavenWidget.ARENA.begin(g,x-3,y-3,width+6,lines.size()*10+4);
        try {
            g.fill(x - 3, y - 3, x + width + 3, y + lines.size() * 10 + 1, 0x90000000);
            for (int i = 0; i < lines.size(); i++) {
                int color = risks.isEmpty() ? 0xFFBBBBBB : i == 0 ? 0xFF000000 | RED : 0xFFFFFFFF;
                g.text(mc.font, lines.get(i), x, y + i * 10, color, true);
            }
        } finally { g.pose().popMatrix(); }
    }

    private static void show(List<ArenaWatch.Alert> alerts) {
        if (enabled && !Extras.off(Extras.killArena) && !alerts.isEmpty()) display(alerts);
    }

    private static void display(List<ArenaWatch.Alert> alerts) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        for (ArenaWatch.Alert a : alerts) {
            LOGGER.info("Arena alert: {} - {}", a.title(), a.detail());
            if (Extras.graphics && Extras.arenaTitle) {
                mc.gui.hud.setTimes(3, 50, 10);
                mc.gui.hud.setSubtitle(Component.literal(a.detail()));
                mc.gui.hud.setTitle(snowrain.ui.RavenWidget.RISK.mark(Component.literal(a.title()).withColor(RED)));
            }
            mc.player.sendSystemMessage(Component.literal("[Arena] " + a.title() + ": " + a.detail()).withColor(RED));
        }
        mc.player.playSound(SoundEvents.BELL_BLOCK, 1, 1);
    }
}
