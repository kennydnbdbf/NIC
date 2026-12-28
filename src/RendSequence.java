package snowrain.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import snowrain.mixin.ClickQueue;

// Only the AOTS path is selectable in Shizo 2.1.0.
final class RendSequence {
 private static final String BONE="STARRED_BONE_BOOMERANG", AXE="AXE_OF_THE_SHREDDED", ATOM="ATOMSPLIT_KATANA";
 private enum Step {OFF,START,BONE_SLOT,THROW,AXE_SLOT,AXE_USE,DEBUFF_SLOT,DEBUFF_USE,ATOM_SLOT,LOAD,CHOOSE,WAIT,WEAPON,VERIFY,PULL}
 private Step step=Step.OFF;
 private int age,pulses,loadout,delay,timeout,menu;
 private boolean atom,debug;
 private String debuff,weapon;
 boolean busy(){return step!=Step.OFF;}
 void stop(){step=Step.OFF;}
 void pulse(){if(pulses>=0)pulses++;}
 void start(boolean atom,boolean spray,boolean term,int slot,int delay,boolean debug){
  this.atom=atom;this.delay=delay;this.debug=debug;
  debuff=spray?"ICE_SPRAY_WAND":"HYPERION";weapon=term?"TERMINATOR":BONE;
  int i=slot-1;
  loadout=14+9*(i/3)+i%3;
  age=0;pulses=-1;menu=-1;step=Step.START;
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
  if(name.equals(id(m.player.getMainHandItem())))return true;
  note(m,"held item changed");stop();return false;
 }
 void tick(Minecraft m){
  if(++age>100){note(m,"timed out");stop();return;}
  if(step!=Step.CHOOSE&&m.gui.screen()!=null){stop();return;}
  note(m,step.name());
  switch(step){
   case START->step=Step.BONE_SLOT;
   case BONE_SLOT->swap(m,BONE,Step.THROW);
   case THROW->{
    if(!holding(m,BONE))return;
    click(m.options.keyUse);pulses=0;step=Step.AXE_SLOT;
   }
   case AXE_SLOT->swap(m,AXE,Step.AXE_USE);
   case AXE_USE->{
    if(!holding(m,AXE))return;
    click(m.options.keyUse);step=Step.DEBUFF_SLOT;
   }
   case DEBUFF_SLOT->swap(m,debuff,Step.DEBUFF_USE);
   case DEBUFF_USE->{
    if(!holding(m,debuff))return;
    click(m.options.keyUse);
    step=atom?Step.ATOM_SLOT:Step.LOAD;
   }
   case ATOM_SLOT->swap(m,ATOM,Step.LOAD);
   case LOAD->{
    if(atom&&!holding(m,ATOM))return;
    m.getConnection().sendCommand("loadout");
    timeout=age+40+delay;step=Step.CHOOSE;
   }
   case CHOOSE->{
    if(age>timeout){note(m,"loadout timed out");stop();return;}
    if(m.gui.screen()==null){if(menu!=-1)stop();return;}
    if(!(m.gui.screen() instanceof ContainerScreen c)||!c.getTitle().getString().contains("Loadout")){stop();return;}
    var chest=c.getMenu();
    if(chest!=m.player.containerMenu||!chest.getCarried().isEmpty()||loadout>=chest.getRowCount()*9){stop();return;}
    if(menu!=-1&&menu!=chest.containerId){stop();return;}
    menu=chest.containerId;
    if(chest.getSlot(loadout).getItem().isEmpty()||delay-->0)return;
    m.gameMode.handleContainerInput(menu,loadout,0,ContainerInput.PICKUP,m.player);
    if(m.player.containerMenu==chest)m.player.closeContainer();
    step=Step.WAIT;
   }
   case WAIT->{if(pulses>=21)step=Step.WEAPON;}
   case WEAPON->swap(m,weapon,Step.VERIFY);
   case VERIFY->{if(holding(m,weapon))step=Step.PULL;}
   case PULL->{if(holding(m,weapon))click(m.options.keyAttack);stop();}
   default->stop();
  }
 }
}
