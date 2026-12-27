package snowrain.ui;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Guard {
 private static Player owner,pending;
 private static int original,selected,attackedSlot;
 private static long until,attackedAt;
 private static InteractionHand hand;

 static boolean shieldPath(String path){
  return (path.startsWith("item/weapons/shields/")||path.startsWith("weapons/shields/"))&&!path.endsWith("_greyed");
 }
 private static boolean shield(ItemStack stack){
  if(stack.isEmpty())return false;
  var model=stack.get(DataComponents.ITEM_MODEL);
  if(model!=null&&model.getNamespace().equals("hypixel_ravengard"))return shieldPath(model.getPath());
  return stack.getItem()==Items.SHIELD;
 }
 private static boolean ready(Player p,ItemStack stack){
  return shield(stack)&&!p.getCooldowns().isOnCooldown(stack);
 }
 static boolean stamina(float value){return value>0&&value<=1;}
 static boolean keep(long now,long deadline,float energy,int slot,int expected){
  return now<deadline&&stamina(energy)&&slot==expected;
 }
 static void register(){
  AttackEntityCallback.EVENT.register((me,level,used,e,hit)->{
   if(level.isClientSide()&&me==Minecraft.getInstance().player&&used==InteractionHand.MAIN_HAND&&
      e instanceof Player target&&target!=me&&target.isAlive()&&!target.isSpectator()&&
      !target.isAlliedTo(me)&&!Targets.corpse(target)&&stamina(me.experienceProgress)){
    pending=me;attackedAt=Util.getMillis();attackedSlot=me.getInventory().getSelectedSlot();
   }
   return InteractionResult.PASS;
  });
 }
 // Only suppress vanilla's automatic key-up for the exact shield NIC started.
 public static boolean holding(Player p){
  return owner==p&&p!=null&&keep(Util.getMillis(),until,p.experienceProgress,p.getInventory().getSelectedSlot(),selected)
   &&p.getUsedItemHand()==hand&&shield(p.getItemInHand(hand))&&shield(p.getUseItem());
 }
 private static void finish(Minecraft m){
  var p=owner;
  owner=null;
  if(m.player!=p||m.level!=p.level()||m.gameMode==null||!p.isAlive())return;
  if(m.options.keyUse.isDown())return; // manual use takes ownership
  if(p.isUsingItem()&&p.getUsedItemHand()==hand&&shield(p.getUseItem()))m.gameMode.releaseUsingItem(p);
  if(selected!=original&&p.getInventory().getSelectedSlot()==selected)p.getInventory().setSelectedSlot(original);
 }
 static boolean tick(Minecraft m,boolean enabled,int durationMs){
  var p=m.player;
  long now=Util.getMillis();
  boolean trigger=p!=null&&pending==p&&now-attackedAt<=150;
  pending=null;
  boolean allowed=enabled&&durationMs>0&&p!=null&&m.gameMode!=null&&m.level==p.level()&&p.isAlive()&&
   !p.isSpectator()&&m.gui.screen()==null&&m.isWindowActive()&&!m.isPaused()&&!m.options.keyUse.isDown()&&stamina(p.experienceProgress);
  if(owner!=null){
   if(!allowed||p!=owner||!p.isUsingItem()||!holding(p))finish(m);
   return true;
  }
  if(!allowed||!trigger||p.isUsingItem())return false;
  var inv=p.getInventory();
  selected=original=inv.getSelectedSlot();
  if(original!=attackedSlot)return false;
  hand=InteractionHand.MAIN_HAND;
  if(!ready(p,p.getMainHandItem())){
   if(ready(p,p.getOffhandItem()))hand=InteractionHand.OFF_HAND;
   else{
    int i=0;
    while(i<9&&!ready(p,inv.getItem(i)))i++;
    if(i==9)return false;
    selected=i;inv.setSelectedSlot(i);
   }
  }
  owner=p;until=now+durationMs;
  m.gameMode.useItem(p,hand);
  if(!p.isUsingItem()||!holding(p))finish(m);
  return true;
 }
}
