package snowrain.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import snowrain.mixin.ClickQueue;

// Both routes share the pulse counter, loadout handler and separate swap/verify/pull ticks.
final class RendSequence {
 private static final String BONE="STARRED_BONE_BOOMERANG", AXE="AXE_OF_THE_SHREDDED";
 enum Step {OFF,START,BONE_SLOT,THROW,HOLD_SLOT,HOLD_USE,LOAD,CHOOSE,WAIT,WEAPON,VERIFY,PULL,CONFIRM}
 private Step step=Step.OFF;
 private final int[] pauses=new int[Step.values().length];
 void pause(Step at,int ticks){pauses[at.ordinal()]=Math.clamp(ticks,0,20);}
 private int age,pulses,loadout,delay,timeout,menu,pullDelay;
 private boolean debug;
 private int interruptions;
 boolean pauseFor(String reason){
  if(debug&&interruptions==0)System.out.println("[NIC Rend] waiting "+step+" "+reason);
  if(++interruptions>5)abort(reason);
  return true;
 }
 void abort(String reason){
  if(debug&&busy())System.out.println("[NIC Rend] stopped: "+reason);
  stop();
 }
 private String weapon,held;
 boolean busy(){return step!=Step.OFF;}
 void stop(){
  if(debug&&busy())System.out.println("[NIC Rend] exit "+step+" tick="+age+" pulses="+pulses);
  step=Step.OFF;
 }
 void sent(Minecraft m){
  if(step!=Step.CONFIRM)return;
  if(debug)System.out.println("[NIC Rend] outgoing attack observed");
  note(m,"attack sent");stop();
 }
 void pulse(){if(pulses>=0)pulses++;}
 void start(boolean ice,boolean term,int slot,int delay,int pullDelay,boolean debug){
  java.util.Arrays.fill(pauses,0);
  held=ice?"ICE_SPRAY_WAND":AXE;
  this.pullDelay=Math.clamp(pullDelay,1,20);
  this.delay=delay;this.debug=debug;
  weapon=term?"TERMINATOR":BONE;
  int i=slot-1;
  loadout=14+9*(i/3)+i%3;
  interruptions=0;age=0;pulses=-1;menu=-1;step=Step.START;
 }
 private static String id(ItemStack stack){
  var data=stack.get(DataComponents.CUSTOM_DATA);
  return data==null?"":data.copyTag().getString("id").orElse("");
 }
 private static void click(KeyMapping key){
  var queue=(ClickQueue)(Object)key;
  queue.nicQueue(queue.nicQueued()+1);
 }
 private void note(Minecraft m,String s){
  if(debug)m.gui.hud.setOverlayMessage(Component.literal("NIC | Rend: "+s),false);
 }
 private void swap(Minecraft m,String expected,Step next){
  var inv=m.player.getInventory();
  for(int i=0;i<9;i++){
   if(!expected.equals(id(inv.getItem(i))))continue;
   inv.setSelectedSlot(i);step=next;return;
  }
  note(m,"missing "+expected);stop();
 }
 private boolean holding(Minecraft m,String name){
  if(name.equals(id(m.player.getMainHandItem()))){
   // Last hotbar selection sent by the client, not a server acknowledgement.
   int sent=((snowrain.mixin.SentSlot)(Object)m.gameMode).nicSentSlot();
   return sent>=0&&sent<9&&sent==m.player.getInventory().getSelectedSlot();
  }
  note(m,"held item changed");abort("expected "+name+", held "+id(m.player.getMainHandItem()));return false;
 }
 void tick(Minecraft m){
  if(pulses>=21&&(step==Step.HOLD_SLOT||step==Step.HOLD_USE||step==Step.LOAD||step==Step.CHOOSE)){
   note(m,"missed Tux window");abort("missed Tux window");return;
  }
  if(step!=Step.CHOOSE&&m.gui.screen()!=null){
   if(step==Step.WAIT&&m.gui.screen() instanceof ContainerScreen c&&c.getTitle().getString().contains("Loadout"))
    pauseFor("loadout still visible");
   else abort("another screen opened");
   return;
  }
  if(step==Step.CHOOSE&&menu!=-1&&m.gui.screen()==null){pauseFor("loadout screen missing");return;}
  if((step==Step.CHOOSE||step==Step.WAIT||step==Step.WEAPON
      ||step==Step.VERIFY||step==Step.PULL)&&m.player.getMainHandItem().isEmpty()){pauseFor("empty hand while loading");return;}
  interruptions=0;
  // Server pulses keep advancing during intentional client waits.
  int index=step.ordinal();
  if(pauses[index]>0){
   note(m,step.name()+" "+pauses[index]+"t");
   pauses[index]--;return;
  }
  if(++age>100){note(m,"timed out");stop();return;}
  note(m,step.name());
  switch(step){
   case START->step=Step.BONE_SLOT;
   case BONE_SLOT->swap(m,BONE,Step.THROW);
   case THROW->{
    if(!holding(m,BONE))return;
    click(m.options.keyUse);pulses=0;step=Step.HOLD_SLOT;
   }
   case HOLD_SLOT->swap(m,held,Step.HOLD_USE);
   case HOLD_USE->{
    if(!holding(m,held))return;
    click(m.options.keyUse);step=Step.LOAD;
   }
   case LOAD->{
    if(!holding(m,held))return;
    m.getConnection().sendCommand("loadout");
    timeout=age+40+delay;step=Step.CHOOSE;
   }
   case CHOOSE->{
    if(!holding(m,held))return;
    if(age>timeout){note(m,"loadout timed out");stop();return;}
    if(m.gui.screen()==null)return;
    if(!(m.gui.screen() instanceof ContainerScreen c)||!c.getTitle().getString().contains("Loadout")){abort("unexpected menu");return;}
    var chest=c.getMenu();
    if(chest!=m.player.containerMenu||!chest.getCarried().isEmpty()||loadout>=chest.getRowCount()*9){abort("invalid menu or cursor occupied");return;}
    if(menu!=-1&&menu!=chest.containerId){abort("menu ID changed");return;}
    menu=chest.containerId;
    if(chest.getSlot(loadout).getItem().isEmpty()||delay-->0)return;
    m.gameMode.handleContainerInput(menu,loadout,0,ContainerInput.PICKUP,m.player);
    if(m.player.containerMenu==chest)m.player.closeContainer();
    step=Step.WAIT;
   }
   case WAIT->{if(pulses>=21&&holding(m,held))step=Step.WEAPON;}
   case WEAPON->{if(holding(m,held))swap(m,weapon,Step.VERIFY);}
   case VERIFY->{if(holding(m,weapon))step=Step.PULL;}
   case PULL->{
    if(!holding(m,weapon)||--pullDelay>0)return;
    if(m.player.isUsingItem()||m.player.isHandsBusy()||m.gui.overlay()!=null||
       ((snowrain.mixin.AttackState)(Object)m).nicMissTime()>0){
     if(pullDelay<=-5){note(m,"attack blocked");stop();}
     return;
    }
    if(debug)System.out.println("[NIC Rend] queued pull tick="+age+" pulses="+pulses);
    step=Step.CONFIRM;timeout=age+3;
    click(m.options.keyAttack);
   }
   case CONFIRM->{
    if(age>=timeout){
     if(debug)System.out.println("[NIC Rend] no outgoing attack observed");
     note(m,"attack not observed");stop();
    }
   }
   default->stop();
  }
 }
}
