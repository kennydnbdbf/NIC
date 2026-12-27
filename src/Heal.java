package snowrain.ui;

import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

final class Heal {
 private static final Set<String> NAMES=Set.of("cool off","heal wounds","recovery","med kit","spring healing","totem of healing");
 private static WeakReference<Object> owner=new WeakReference<>(null);
 private static final Gate gate=new Gate();
 static final class Gate {
  boolean spent;
  long readyAt;
  boolean low(float hp,float max,int percent,long now){
   if(!Float.isFinite(max)||!Float.isFinite(hp)||max<=0||hp<=0)return false;
   if(hp*100>=max*percent){spent=false;return false;}
   return !spent&&now>=readyAt;
  }
  void used(long now,long delay){spent=true;readyAt=now+delay;}
 }
 static boolean known(String name){return NAMES.contains(Loot.clean(name).toLowerCase(Locale.ROOT));}
 static boolean healing(ItemStack stack){
  if(stack.isEmpty())return false;
  String name=Loot.clean(stack.getHoverName().getString());
  if(name.startsWith("Ability:"))return known(name.substring(8));
  if(known(name)&&stack.has(DataComponents.LORE))return true;
  var id=stack.get(DataComponents.ITEM_MODEL);
  if(id==null||!id.getNamespace().equals("hypixel_ravengard"))return false;
  String path=id.getPath();
  return (path.startsWith("ui/menu/button/")||path.startsWith("ui/menu/overlay/ability_node/"))&&
    known(path.substring(path.lastIndexOf('/')+1).replace('_',' '));
 }
 static void register(){
  ClientReceiveMessageEvents.GAME.register(Heal::message);
  ClientReceiveMessageEvents.GAME_CANCELED.register(Heal::message);
 }
 private static void message(Component msg,boolean overlay){
  if(overlay||!Chests.active())return;
  String line=Loot.clean(msg.getString());
  if(line.startsWith("You used your ")&&line.endsWith(" ability!")&&line.length()>23&&known(line.substring(14,line.length()-9)))
   gate.used(Util.getMillis(),50000);
  String suffix=" ability is ready again!";
  if(line.startsWith("Your ")&&line.endsWith(suffix)&&line.length()>5+suffix.length()&&known(line.substring(5,line.length()-suffix.length())))
   gate.readyAt=0;
 }
 static boolean tick(Minecraft m,boolean enabled,int thresholdPercent){
  var p=m.player;
  if(owner.get()!=p){owner=new WeakReference<>(p);gate.readyAt=0;gate.spent=false;}
  if(!enabled||p==null||m.level==null||m.gameMode==null||m.getConnection()==null||!Chests.active()||
     !Roster.playing(m.level,System.nanoTime())||m.gui.screen()!=null||!m.isWindowActive()||p.isSpectator()||
     p.isDeadOrDying()||p.containerMenu!=p.inventoryMenu||!p.inventoryMenu.getCarried().isEmpty())return false;
  long now=Util.getMillis();
  if(!gate.low(p.getHealth(),p.getMaxHealth(),thresholdPercent,now)||p.isUsingItem()||
     m.options.keySwapOffhand.isDown()||m.options.keyDrop.isDown())return false;
  // Ravengard Plus maps swap to inventory-menu slot 4 and drop to slot 1.
  for(int index=1;index>=0;index--){
   ItemStack stack=p.inventoryMenu.getSlot(index==1?4:1).getItem();
   if(!healing(stack)||p.getCooldowns().isOnCooldown(stack))continue;
   long delay=50000;
   if(Loot.available)try{
    if(com.seniors.ravengardplus.client.ability.AbilityCooldownTracker.remainingText(index)!=null)continue;
    double seconds=com.seniors.ravengardplus.client.item.LoreValueParser.findDuration(stack,"Cooldown");
    if(seconds>=1&&seconds<=600)delay=Math.round(seconds*1000);
   }catch(LinkageError|RuntimeException unavailable){continue;}
   if(index==1){
    p.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,BlockPos.ZERO,Direction.DOWN));
   }else{
    // Never invoke vanilla drop with an occupied hand, even in a real match.
    var inv=p.getInventory();
    int original=inv.getSelectedSlot();
    int empty=inv.getSelectedItem().isEmpty()?original:inv.getFreeSlot();
    if(empty<0||empty>=9||!inv.getItem(empty).isEmpty())continue;
    inv.setSelectedSlot(empty);
    try{
     if(!inv.getSelectedItem().isEmpty())continue;
     // Keep the game mode's selected-slot cache unchanged across the temporary switch.
     p.connection.send(new ServerboundSetCarriedItemPacket(empty));
     p.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.DROP_ITEM,BlockPos.ZERO,Direction.DOWN));
    }finally{
     inv.setSelectedSlot(original);
     if(empty!=original)p.connection.send(new ServerboundSetCarriedItemPacket(original));
    }
   }
   gate.used(now,delay);
   return true;
  }
  return false;
 }
}
