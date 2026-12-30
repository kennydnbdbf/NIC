package snowrain.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.phys.Vec3;

// Supply geometry and timing adapted from IQ 1.0.8 (see LICENSE_IQ.txt).
final class NoPre {
 record Spot(String name,Vec3 center,int radius,String second,Vec3 other,int reach){
  String missing(boolean primary,boolean secondary){
   return !primary?name:secondary?null:second;
  }
 }
 static final Spot[] spots={
  new Spot("Triangle",new Vec3(-67.5,77,-122.5),15,"Shop",new Vec3(-81,76,-143),18),
  new Spot("X",new Vec3(-142.5,77,-151),30,"X Cannon",new Vec3(-143,76,-125),16),
  new Spot("Equals",new Vec3(-65.5,76,-87.5),15,null,null,0),
  new Spot("Slash",new Vec3(-113.5,77,-68.5),15,"Square",new Vec3(-143,76,-80),20)
 };
 static boolean enabled;
 private static Spot locked;
 private static boolean done,force;
 private static long first,empty;
 private static int scans;
 static void reset(){locked=null;done=force=false;first=empty=-1;scans=0;}
 static Spot detect(Vec3 pos){
  for(var s:spots)if(s.center.distanceToSqr(pos)<s.radius*s.radius)return s;
  return null;
 }
 private static void lock(Minecraft m){
  if(locked!=null||m.player==null)return;
  locked=detect(m.player.position());
  if(enabled&&locked!=null)KuudraHud.notice(m,"Pre Spot detected: §e"+locked.name+"§f!");
 }
 static void message(String line){
  if(done||!enabled&&!PearlRoutes.enabled())return;
  if(line.startsWith("[NPC] Elle: Head over to the main platform"))lock(Minecraft.getInstance());
  if(line.startsWith("[NPC] Elle: Not again!"))force=true;
 }
 static Vec3 supply(double x,double z,float yaw){
  double angle=Math.toRadians(yaw+130d);
  return new Vec3(x+3.7*Math.cos(angle),75,z+3.7*Math.sin(angle));
 }
 static boolean ready(int count,long ms,long delay){
  if(count>0){
   if(first<0)first=ms;
   return count>2||ms-first>=250;
  }
  if(force)return true;
  if(ms<delay)return false;
  if(empty<0)empty=ms;
  return ++scans>=3&&ms-empty>=350;
 }
 static void tick(Minecraft m,long ms){
  if(done||m.player.tickCount%2!=0||ms>20000)return;
  boolean primary=false,secondary=false;
  int count=0;
  for(var e:m.level.entitiesForRendering()){
   if(!(e instanceof Giant giant)||!giant.isAlive()||giant.getY()>=67||!DoublePearl.skull(giant.getMainHandItem()))continue;
   if(count++==0)lock(m);
   var p=supply(giant.getX(),giant.getZ(),giant.getYRot());
   PearlRoutes.observe(p.x,p.z);
   if(locked!=null){
    primary|=p.distanceToSqr(locked.center)<324;
    secondary|=locked.other!=null&&p.distanceToSqr(locked.other)<locked.reach*locked.reach;
   }
  }
  if(!ready(count,ms,Metrics.supplyDelay(m)))return;
  lock(m);
  if(locked==null){if(count>=6||force)done=true;return;}
  done=true;
  String call=locked.missing(primary,secondary);
  if(call==null)return;
  PearlRoutes.found(call);
  if(enabled&&m.getConnection()!=null)m.getConnection().sendCommand("pc No "+call+"!");
 }
}
