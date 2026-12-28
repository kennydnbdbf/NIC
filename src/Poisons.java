package nic.kuudra;
import net.minecraft.client.Minecraft;
import snowrain.ui.Prefs;

final class Poisons {
 private static final PoisonRefill refill=new PoisonRefill();
 static void message(Minecraft m,String raw,long now){
  if(!Prefs.poisonGfs||!refill.ready(raw,now))return;
  var server=m.getCurrentServer();
  var p=m.player;
  if(server==null||!Party.HOST.matcher(server.ip).matches()||p==null||m.level==null||
     m.getConnection()==null||!p.isAlive()||p.isSpectator()||
     !Waypoints.inHollow(m,Prefs.poisonT5))return;
  String name=Prefs.twilight?"Twilight Arrow Poison":"Toxic Arrow Poison";
  int held=0;
  var inv=p.getInventory();
  for(int i=0;i<inv.getContainerSize();i++){
   var stack=inv.getItem(i);
   if(!stack.isEmpty()&&Session.FORMAT.matcher(stack.getHoverName().getString()).replaceAll("").contains(name))
    held+=stack.getCount();
  }
  String command=refill.request(now,Prefs.twilight,Prefs.poisonTarget,held);
  if(command!=null)m.getConnection().sendCommand(command);
 }
}
