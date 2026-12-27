package snowrain.ui;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

final class Combat {
 static boolean wand,mobs,heal,guard;
 static int threshold=35,duration=350;
 static void load(Properties p){
  wand=Boolean.parseBoolean(p.getProperty("combat.wand"));
  mobs=Boolean.parseBoolean(p.getProperty("combat.mobs"));
  heal=Boolean.parseBoolean(p.getProperty("combat.heal"));
  guard=Boolean.parseBoolean(p.getProperty("combat.guard"));
  threshold=Alerts.number(p,"combat.threshold",35,1,100);
  duration=Alerts.number(p,"combat.duration",350,50,2000);
 }
 static void save(Properties p){
  p.setProperty("combat.wand",""+wand);
  p.setProperty("combat.mobs",""+mobs);
  p.setProperty("combat.heal",""+heal);
  p.setProperty("combat.guard",""+guard);
  p.setProperty("combat.threshold",""+threshold);
  p.setProperty("combat.duration",""+duration);
 }
 static boolean ready(Minecraft m){
  return Chests.active()&&Roster.playing(m.level,System.nanoTime())&&m.player!=null&&m.gameMode!=null&&
   !m.player.isSpectator()&&m.player.isAlive()&&m.isWindowActive()&&!m.isPaused()&&
   m.gui.screen()==null&&m.gui.overlay()==null&&!dev.targethealth.client.Extras.killed;
 }
 static void register(){
  Guard.register();Heal.register();
  ClientTickEvents.END_CLIENT_TICK.register(Combat::tick);
 }
 static void tick(Minecraft m){
  boolean active=ready(m);
  if(Guard.tick(m,active&&guard,duration))return;
  if(Heal.tick(m,active&&heal,threshold))return;
  if(active&&wand)Wand.tick(m,mobs);
  else if(!wand||m.level==null||!Chests.active())Wand.reset();
 }
}
