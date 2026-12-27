package nic.kuudra;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import snowrain.ui.Prefs;

final class Pearls {
 private static Object world;
 private static PearlRefill refill=new PearlRefill();
 static void tick(Minecraft m){
  if(!Prefs.pearls&&world==null)return;
  if(world!=m.level||!Prefs.pearls){
   if(world!=null)refill=new PearlRefill();
   world=Prefs.pearls?m.level:null;
   return;
  }
  var p=m.player;
  var server=m.getCurrentServer();
  if(p==null||m.level==null||server==null||m.getConnection()==null||
     !Party.HOST.matcher(server.ip).matches()||!p.isAlive()||p.isSpectator()||
     p.tickCount<60||m.gui.screen()!=null||p.containerMenu!=p.inventoryMenu||
     !p.inventoryMenu.getCarried().isEmpty()){
   refill.pause();return;
  }
  if(p.tickCount%5!=0)return;
  if(!Waypoints.inHollow(m)){refill.pause();return;}
  var inv=p.getInventory();
  int total=0;
  for(int i=0;i<inv.getContainerSize();i++){
   var stack=inv.getItem(i);
   if(stack.getItem()==Items.ENDER_PEARL)total+=stack.getCount();
  }
  String command=refill.request(System.nanoTime()/1000000,total,Prefs.pearlTimer,Prefs.pearlThreshold,Prefs.pearlDelay);
  if(command!=null)m.getConnection().sendCommand(command);
 }
}
