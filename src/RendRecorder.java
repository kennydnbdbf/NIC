package snowrain.ui;

import com.mojang.datafixers.util.Pair;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSwingAnimationPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class RendRecorder {
   private static final int LIMIT = 50000;
   private static final long RECENT = 2000000000L;
   static final Path DIR = Path.of("config", "necroniscool", "rend");
   static boolean enabled = true;
   private static volatile RendRecorder.Log live;

   static void register() {
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)var0 -> {
         RendRecorder.Log var1 = live;
         live = null;
         if (var1 != null) {
            try {
               System.out.println("[NIC] Rend log saved: " + write(var1));
            } catch (Exception var3) {
               System.out.println("[NIC] Rend log could not be saved: " + var3);
            }
         }
      });
   }

   static void tick(Minecraft var0, boolean var1, int var2) {
      RendRecorder.Log var3 = live;
      ClientPacketListener var4 = var0.getConnection();
      boolean var5 = enabled && var1 && var0.level != null && var0.player != null && var4 != null;
      if (var3 != null && (!var5 || var3.channel != var4.getConnection())) {
         finish(var0, var3);
         var3 = null;
      }

      if (var5) {
         if (var3 == null) {
            var3 = new RendRecorder.Log(var4.getConnection());
            var3.add("client", "P4_START", -1, "", "tracker=v7 recorded_by=" + var0.player.getGameProfile().name() + " swing_window=" + var2 + "ms");
            live = var3;
            System.out.println("[NIC] Rend recorder started");
            KuudraHud.notice(var0, "Rend recorder started");
         }

         MagmaCube var6 = KuudraHud.boss();
         int var7 = var6 == null ? -1 : var6.getId();
         if (var7 != var3.boss) {
            var3.boss = var7;
            if (var6 != null) {
               var3.names.put(var7, "Kuudra");
               var3.hp = Float.NaN;
               var3.add("client", "BOSS_FOUND", var7, "", "", var6.getHealth(), Float.NaN, "");
            }
         }

         for (AbstractClientPlayer var9 : var0.level.players()) {
            String var10 = var9.getGameProfile().name();
            var3.names.put(var9.getId(), var10);
            ItemStack var11 = var9.getMainHandItem();
            if (var3.held.put(var10, var11) != var11) {
               PlayerInfo var12 = var4.getPlayerInfo(var9.getUUID());
               var3.add(
                  "client",
                  "HELD",
                  var9.getId(),
                  describe(var11),
                  (var9 == var0.player ? "self " : "") + "tab_ping=" + (var12 == null ? "?" : var12.getLatency())
               );
            }
         }
      }
   }

   static void swing(Player var0, String var1) {
      RendRecorder.Log var2 = live;
      if (var2 != null) {
         String var3 = describe(var0.getMainHandItem());
         String var4 = var0.getGameProfile().name();
         var2.swings.put(var4, new RendRecorder.Swing(System.nanoTime(), var3));
         var2.names.put(var0.getId(), var4);
         var2.add("client", "SWING", var0.getId(), var3, var1);
      }
   }

   static void health(float var0, double var1) {
      RendRecorder.Log var3 = live;
      if (var3 != null && var0 != var3.hp) {
         float var4 = var3.hp - var0;
         var3.hp = var0;
         long var5 = System.nanoTime();
         StringJoiner var7 = new StringJoiner("; ", "recent_swings=[", "]");
         var3.swings
            .entrySet()
            .stream()
            .filter(var2 -> var5 - var2.getValue().at <= 2000000000L)
            .sorted(Comparator.comparingLong(var2 -> var5 - var2.getValue().at))
            .forEach(var3x -> var7.add(var3x.getKey() + " " + (var5 - var3x.getValue().at) / 1000000L + "ms " + var3x.getValue().item));
         var3.add(
            "client", var4 >= 1000.0F ? "HEALTH_PULL_SIZED" : "HEALTH", var3.boss, "", "", var0, var4, String.format(Locale.ROOT, "own_y=%.1f %s", var1, var7)
         );
      }
   }

   static void sound(double var0) {
      RendRecorder.Log var2 = live;
      if (var2 != null) {
         var2.add("client", "REND_SOUND", var2.boss, "", String.format(Locale.ROOT, "distance_to_kuudra=%.1f", var0));
      }
   }

   // Preserve the actual client-thread dispatch order and packet times.
   // Legacy CSV rows have rounded times and cannot recover ordering within a tick.
   static void input(double at,String action,Object... fields){
      Log log=live;
      if(log==null)return;
      StringBuilder detail=new StringBuilder().append(at).append('\t').append(action);
      for(Object field:fields)detail.append('\t').append(field.toString().replace('\t',' '));
      log.add("client","REND_INPUT",-1,"",detail.toString());
   }

   static void verdict(String var0) {
      RendRecorder.Log var1 = live;
      if (var1 != null) {
         var1.add("client", "TRACKER", var1.boss, "", KuudraTiming.clean(var0));
      }
   }

   public static void incoming(Connection var0, Packet<?> var1) {
      RendRecorder.Log var2 = live;
      if (var2 != null && var2.channel == var0) {
         if (!(var1 instanceof BundlePacket<?> var3)) {
            incoming(var2, var1);
         } else {
            for (Packet var5 : var3.subPackets()) {
               incoming(var2, var5);
            }
         }
      }
   }

   private static void incoming(RendRecorder.Log var0, Packet<?> var1) {
      int var2 = var0.boss;
      Objects.requireNonNull(var1);
      switch (var1) {
         case ClientboundPingPacket var5:
            if (var5.getId() != 0) {
               var0.ticks.incrementAndGet();
            }
            break;
         case ClientboundSwingAnimationPacket var6:
            var0.add("net", "SWING_PACKET", var6.entityId(), "", var6.hand() + " " + var6.animation().type() + " duration=" + var6.animation().duration());
            break;
         case ClientboundSetEquipmentPacket var7:
            for (Pair var16 : var7.getSlots()) {
               if (var16.getFirst() == EquipmentSlot.MAINHAND) {
                  var0.add("net", "EQUIP_PACKET", var7.getEntity(), describe((ItemStack)var16.getSecond()), "");
               }
            }
            break;
         case ClientboundSetEntityDataPacket var8 when var8.id() == var2:
            StringJoiner var15 = new StringJoiner(" ");

            for (DataValue var18 : var8.packedItems()) {
               String var19 = String.valueOf(var18.value());
               var15.add(var18.id() + "=" + (var19.length() > 60 ? var19.substring(0, 60) : var19));
            }

            var0.add("net", "BOSS_DATA_PACKET", var2, "", var15.toString());
            break;
         case ClientboundDamageEventPacket var9 when var9.entityId() == var2:
            var0.add(
               "net",
               "BOSS_DAMAGE_PACKET",
               var2,
               "",
               "type=" + var9.sourceType().getRegisteredName() + " cause=" + var9.sourceCauseId() + " direct=" + var9.sourceDirectId()
            );
            break;
         case ClientboundHurtAnimationPacket var10 when var10.id() == var2:
            var0.add("net", "BOSS_HURT_PACKET", var2, "", "");
            break;
         case ClientboundAnimatePacket var11 when var11.getId() == var2:
            var0.add("net", "BOSS_ANIMATE_PACKET", var2, "", "action=" + var11.getAction());
            break;
         case ClientboundSoundPacket var12:
            var0.add(
               "net",
               "SOUND_PACKET",
               -1,
               "",
               String.format(
                  Locale.ROOT,
                  "%s volume=%.2f pitch=%.2f at=%.1f/%.1f/%.1f",
                  ((SoundEvent)var12.getSound().value()).location(),
                  var12.getVolume(),
                  var12.getPitch(),
                  var12.getX(),
                  var12.getY(),
                  var12.getZ()
               )
            );
            break;
         case ClientboundSoundEntityPacket var13:
            var0.add(
               "net",
               "SOUND_PACKET",
               var13.getId(),
               "",
               String.format(Locale.ROOT, "%s volume=%.2f pitch=%.2f", ((SoundEvent)var13.getSound().value()).location(), var13.getVolume(), var13.getPitch())
            );
            break;
         default:
      }
   }

   public static void outgoing(Connection var0, Packet<?> var1) {
      RendRecorder.Log var2 = live;
      if (var2 != null && var2.channel == var0) {
         String var4 = "";
         String var3;
         switch (var1) {
            case ServerboundPunchPacket var7:
               var3 = "PUNCH_SENT";
               break;
            case ServerboundAttackPacket var8:
               var3 = "ATTACK_SENT";
               var4 = "target=" + var8.entityId() + (var8.entityId() == var2.boss ? " (Kuudra)" : "");
               break;
            case ServerboundInteractPacket var9:
               var3 = "INTERACT_SENT";
               var4 = "target=" + var9.entityId() + " " + var9.hand();
               break;
            case ServerboundUseItemPacket var10:
               var3 = "USE_SENT";
               var4 = var10.hand().toString();
               break;
            case ServerboundUseItemOnPacket var11:
               var3 = "USE_ON_SENT";
               var4 = var11.hand().toString();
               break;
            case ServerboundPlayerActionPacket var12:
               var3 = "ACTION_SENT";
               var4 = var12.getAction().toString();
               break;
            case ServerboundSetCarriedItemPacket var13:
               var3 = "SLOT_SENT";
               var4 = "slot=" + (var13.getSlot() + 1);
               break;
            default:
               return;
         }

         Minecraft var5 = Minecraft.getInstance();
         LocalPlayer var14 = var5.player;
         if (var14 != null) {
            var2.add("out", var3, var14.getId(), var5.isSameThread() ? describe(var14.getMainHandItem()) : "", var4);
         }
      }
   }

   static String describe(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         String var1 = KuudraTiming.clean(var0.getHoverName().getString());
         CustomData var2 = (CustomData)var0.get(DataComponents.CUSTOM_DATA);
         if (var2 == null) {
            return var1;
         } else {
            CompoundTag var3 = var2.copyTag();
            String var4 = var3.getStringOr("id", "");
            int var5 = var3.getCompoundOrEmpty("enchantments").getIntOr("ultimate_rend", 0);
            return var1 + (var4.isEmpty() ? "" : " [" + var4 + "]") + (var5 == 0 ? "" : " rend=" + var5);
         }
      } else {
         return "Empty hand";
      }
   }

   private static void finish(Minecraft var0, RendRecorder.Log var1) {
      live = null;
      var1.add("client", "P4_END", -1, "", var1.count.get() > 50000 ? "row limit reached, later rows were dropped" : "");
      Thread.startVirtualThread(() -> {
         String var2;
         try {
            var2 = "Rend log saved: " + write(var1);
         } catch (Throwable var4) {
            var2 = "Rend log could not be saved: " + var4;
         }

         String var3 = var2;
         System.out.println("[NIC] " + var3);
         var0.execute(() -> {
            if (var0.player != null) {
               KuudraHud.notice(var0, var3);
            }
         });
      });
   }

   private static Path write(RendRecorder.Log var0) throws IOException {
      var var1 = new ArrayList<>(var0.rows);
      var1.sort(Comparator.comparingLong(RendRecorder.Row::at));
      StringBuilder var2 = new StringBuilder("\ufeffms,server_tick,source,event,entity,player,item,boss_hp,drop_hp,drop_m,detail\n");

      for (RendRecorder.Row var4 : var1) {
         String var5 = var4.entity < 0 ? "" : var0.names.get(var4.entity);
         if (var5 != null || !var4.event.equals("SWING_PACKET") && !var4.event.equals("EQUIP_PACKET")) {
            var2.append(String.format(Locale.ROOT, "%.1f", (var4.at - var0.start) / 1000000.0))
               .append(',')
               .append(var4.tick)
               .append(',')
               .append(var4.source)
               .append(',')
               .append(var4.event)
               .append(',')
               .append(var4.entity < 0 ? "" : var4.entity)
               .append(',')
               .append(quote(var5 == null ? "" : var5))
               .append(',')
               .append(quote(var4.item))
               .append(',')
               .append(number(var4.hp, 1.0))
               .append(',')
               .append(number(var4.drop, 1.0))
               .append(',')
               .append(number(var4.drop, 0.0096))
               .append(',')
               .append(quote(var4.detail))
               .append('\n');
         }
      }

      Files.createDirectories(DIR);
      Path var6 = DIR.resolve("rend-" + var0.date.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS", Locale.ROOT)) + ".csv");
      Files.writeString(var6, var2, StandardCharsets.UTF_8);
      return var6;
   }

   private static String number(float var0, double var1) {
      return Float.isNaN(var0) ? "" : String.format(Locale.ROOT, "%.2f", var0 * var1);
   }

   static String quote(String var0) {
      return "\"" + var0.replace("\"", "\"\"").replaceAll("[\\r\\n]+", " ") + "\"";
   }

   private static final class Log {
      final long start = System.nanoTime();
      final LocalDateTime date = LocalDateTime.now();
      final Connection channel;
      final Queue<RendRecorder.Row> rows = new ConcurrentLinkedQueue<>();
      final AtomicInteger count = new AtomicInteger();
      final AtomicInteger ticks = new AtomicInteger();
      volatile int boss = -1;
      final Map<Integer, String> names = new HashMap<>();
      final Map<String, ItemStack> held = new HashMap<>();
      final Map<String, RendRecorder.Swing> swings = new HashMap<>();
      float hp = Float.NaN;

      Log(Connection var1) {
         this.channel = var1;
      }

      void add(String var1, String var2, int var3, String var4, String var5, float var6, float var7, String var8) {
         if (this.count.incrementAndGet() <= 50000) {
            this.rows.add(new RendRecorder.Row(System.nanoTime(), this.ticks.get(), var1, var2, var3, var4, var5, var6, var7, var8));
         }
      }

      void add(String var1, String var2, int var3, String var4, String var5) {
         this.add(var1, var2, var3, "", var4, Float.NaN, Float.NaN, var5);
      }
   }

   private record Row(long at, int tick, String source, String event, int entity, String player, String item, float hp, float drop, String detail) {
   }

   private record Swing(long at, String item) {
   }
}
