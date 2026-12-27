package snowrain.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import java.lang.ref.WeakReference;
public final class Metrics {
 private static final Rates rates=new Rates();
 private static WeakReference<Object> level=new WeakReference<>(null);
 private static WeakReference<Object> connection=new WeakReference<>(null);
 private static void sync(Minecraft m){
  if(connection.get()!=m.getConnection()||level.get()!=m.level){
   rates.clear();connection=new WeakReference<>(m.getConnection());level=new WeakReference<>(m.level);
  }
 }
 public static void time(long tick){
  var m=Minecraft.getInstance();sync(m);
  if(m.level!=null)rates.sample(tick,System.nanoTime(),m.level.tickRateManager().tickrate());
 }
 public static void players(ClientboundPlayerInfoUpdatePacket packet){
  if(!packet.actions().contains(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LATENCY))return;
  var m=Minecraft.getInstance();sync(m);
  if(m.getConnection()==null)return;
  var id=m.getConnection().getLocalGameProfile().id();
  for(var entry:packet.entries())if(id.equals(entry.profileId())){rates.ping(entry.latency(),System.nanoTime());break;}
 }
 static String ping(Minecraft m,long now){
  sync(m);
  if(m.hasSingleplayerServer())return "Local";
  int ms=rates.latency(now);
  return ms<0?"Ping --":ms+" ms";
 }
 static String tps(Minecraft m,long now){
  sync(m);
  if(m.level!=null&&m.level.tickRateManager().isFrozen())return "Frozen";
  double t=rates.tps(now);
  return t<0?"TPS --":"~"+Math.round(t*10)/10.0+" TPS";
 }
}
