package snowrain.ui;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

public final class RendSignals {
 private static final Map<Packet<?>,Long> arrivals=Collections.synchronizedMap(new IdentityHashMap<>());
 private static final Map<Player,ItemStack> held=new WeakHashMap<>();
 private static final Map<Player,String> helmets=new WeakHashMap<>();
 private static volatile boolean active;
 static final RendChat chat=new RendChat();
 private static RendTracker tracker=new RendTracker();

 static void reset(){
  active=false;chat.clear();
  arrivals.clear();held.clear();helmets.clear();
  tracker=new RendTracker();
 }
 static void reappeared(){
  tracker.reappeared();
  held.clear();helmets.clear();
  RendRecorder.input(now(),"reset");
 }
 private static double now(){return System.nanoTime()/1e6;}
 private static void drain(double at){
  RendRecorder.input(at,"flush");
  RendTracker.Pull pull;
  while((pull=tracker.next(at))!=null)KuudraHud.report(pull);
  chat.drain(at,tracker.chatLimit(),message->KuudraHud.notice(Minecraft.getInstance(),message));
 }
 static void tick(Minecraft m,boolean enabled){
  if(!enabled){
   if(active){drain(Double.POSITIVE_INFINITY);reset();}
   return;
  }
  active=true;
  double at=now();
  for(Player p:m.level.players()){
   ItemStack stack=p.getMainHandItem();
   if(held.put(p,stack)!=stack)hold(p,stack,at);
  }
  drain(at);
 }
 // Network thread: timestamp only. Player and world reads run on the client thread.
 public static void incoming(Packet<?> packet){
  if(!active)return;
  if(packet instanceof BundlePacket<?> bundle){
   for(var sub:bundle.subPackets())incoming(sub);
  }else if(packet instanceof ClientboundSwingAnimationPacket||
           packet instanceof ClientboundSetEntityDataPacket||
           packet instanceof ClientboundSetEquipmentPacket||
           packet instanceof ClientboundSoundPacket sound&&kind(sound)!=0){
   if(arrivals.size()>=4096)arrivals.clear();
   arrivals.put(packet,System.nanoTime());
  }
 }
 private static double arrived(Packet<?> packet){
  Long time=arrivals.remove(packet);
  return time==null?now():time/1e6;
 }
 static void forget(ClientboundSetEntityDataPacket packet){if(active)arrivals.remove(packet);}
 private static int kind(ClientboundSoundPacket p){
  String path=p.getSound().value().location().getPath();
  if(path.equals("entity.zombie.break_wooden_door")&&Math.abs(p.getVolume()-.75f)<.01f&&Math.abs(p.getPitch()-1.19f)<.02f)return 1;
  if(path.equals("entity.generic.hurt")&&Math.abs(p.getVolume()-.6f)<.01f&&Math.abs(p.getPitch()-.75f)<.01f)return 2;
  return 0;
 }
 public static void sound(ClientboundSoundPacket p){
  if(!active)return;
  int type=kind(p);
  if(type==0)return;
  double at=arrived(p);
  var boss=KuudraHud.boss();
  if(boss==null)return;
  double distance=Math.sqrt(boss.getBoundingBox().distanceToSqr(new Vec3(p.getX(),p.getY(),p.getZ())));
  if(type==1)RendRecorder.sound(distance);
  if(distance>2.5)return;
  tracker.noise(type==1,at,p.getX(),p.getY(),p.getZ());
  RendRecorder.input(at,type==1?"sound":"hurt",p.getX(),p.getY(),p.getZ());
 }
 public static void equipment(ClientboundSetEquipmentPacket p){
  if(!active)return;
  double at=arrived(p);
  Minecraft m=Minecraft.getInstance();
  if(m.level==null||!(m.level.getEntity(p.getEntity()) instanceof Player player)||player==m.player)return;
  for(var slot:p.getSlots())if(slot.getFirst()==EquipmentSlot.MAINHAND)hold(player,slot.getSecond(),at);
 }
 private static void hold(Player player,ItemStack stack,double at){
  String name=player.getGameProfile().name(),id=tag(stack).getStringOr("id","");
  double original=tracker.hold(name,id,at);
  RendRecorder.input(at,"hold",name,id);
  if(Double.isFinite(original))KuudraHud.swung(player,id,original,helmets.remove(player));
 }
 public static void swing(ClientboundSwingAnimationPacket packet){
  if(!active)return;
  double at=arrived(packet);
  Minecraft m=Minecraft.getInstance();
  if(packet.hand()==net.minecraft.world.InteractionHand.MAIN_HAND&&m.level!=null&&
      m.level.getEntity(packet.entityId()) instanceof Player p&&p!=m.player)swing(p,false,at);
 }
 public static void outgoing(Connection connection,Packet<?> packet){
  if(!active||!(packet instanceof ServerboundPunchPacket||packet instanceof ServerboundAttackPacket))return;
  Minecraft m=Minecraft.getInstance();
  if(m.isSameThread()&&m.player!=null&&m.getConnection()!=null&&m.getConnection().getConnection()==connection)
   swing(m.player,true,now());
 }
 private static void swing(Player player,boolean self,double at){
  var data=tag(player.getMainHandItem());
  String id=data.getStringOr("id",""),name=player.getGameProfile().name();
  boolean rend=data.getCompoundOrEmpty("enchantments").getIntOr("ultimate_rend",0)>0;
  double original=tracker.swing(name,id,rend,self,at);
  RendRecorder.input(at,"swing",name,id,rend,self);
  if(Double.isFinite(original))KuudraHud.swung(player,id,original,null);
  else if(!self&&!RendTracker.pulls(id))helmets.put(player,KuudraHud.helmet(player));
 }
 static Float health(ClientboundSetEntityDataPacket p){
  for(var data:p.packedItems())if(data.id()==9&&data.value() instanceof Float hp)return hp;
  return null;
 }
 static void damage(ClientboundSetEntityDataPacket p,float hp,int window,boolean visible){
  double at=arrived(p);
  Minecraft m=Minecraft.getInstance();
  var info=m.player!=null&&m.getConnection()!=null?m.getConnection().getPlayerInfo(m.player.getUUID()):null;
  int ping=info==null?-1:info.getLatency();
  if(ping<10||ping>600)ping=-1;
  tracker.health(hp,at,window,ping,visible);
  RendRecorder.input(at,"health",hp,visible,window,ping);
 }
 private static CompoundTag tag(ItemStack stack){
  CustomData data=stack.get(DataComponents.CUSTOM_DATA);
  return data==null?new CompoundTag():data.copyTag();
 }
}
