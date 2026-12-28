package snowrain.ui;
import java.util.*;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import nic.kuudra.Waypoints;

public final class KuudraActions {
 private enum Flag {
  REND, ATOM(true), SPRAY, TERM, P4(true), DEBUG,
  CANNON, CLOSE(true), MIDDLE(true),
  WAND, RAGING,
  CRATE, HOLD(true), Y_CHECK(true), ROD(true), INSTANT(true), GROUND(true), ANGLE(true);
  final boolean initial;
  boolean on;
  Flag(){this(false);}
  Flag(boolean initial){this.initial=on=initial;}
  void flip(){on=!on;}
  void row(Menu m,String text,String hint){m.add(27,text,hint,on,this::flip);}
  void choose(Menu m,String text,String hint,String first,String second){m.add(27,text,hint,on?second:first,this::flip);}
  void group(Menu m,String text,String hint,Runnable body){m.group(switch(this){case CRATE->Menu.P1;case CANNON->Menu.P3;default->Menu.P4;},text,text,hint,on,this::flip,body);}
 }
 private enum Number {
  SLOT("Tux slot",1,9,4), SWAP("Loadout delay",0,10,0),
  FIRST("First cast",0,20,0), SECOND("Second cast",0,20,2),
  REACH("Crate reach",10,80,45), HEIGHT("Maximum Y",70,80,77), FOV("Crate FOV",30,360,180);
  final String label;
  final int min,max,initial;
  int value;
  Number(String label,int min,int max,int value){this.label=label;this.min=min;this.max=max;this.initial=this.value=value;}
  void row(Menu m,String hint,String suffix){m.add(27,label,hint,(this==REACH?String.format(Locale.ROOT,"%.1f",value/10d):""+value)+suffix,()->{});}
 }
 private static final Map<String,Number> controls=new HashMap<>();
 static {for(Number n:Number.values())controls.put(n.label,n);}
 static int min(String s){var n=controls.get(s);return n==null?-1:n.min;}
 static int max(String s){return controls.get(s).max;}
 static int current(String s){return controls.get(s).value;}
 static boolean update(String s,int value){
  var n=controls.get(s);if(n==null)return false;
  n.value=Math.clamp(value,n.min,n.max);return true;
 }
 static void load(Properties p){
  for(Flag f:Flag.values())f.on=Boolean.parseBoolean(p.getProperty("kuudra.actions."+f.name(),""+f.initial));
  for(Number n:Number.values())n.value=Alerts.number(p,"kuudra.actions."+n.name(),n.initial,n.min,n.max);
 }
 static void save(Properties p){
  for(Flag f:Flag.values())p.setProperty("kuudra.actions."+f.name(),""+f.on);
  for(Number n:Number.values())p.setProperty("kuudra.actions."+n.name(),""+n.value);
 }
 static void settings(Menu m){
  Flag.REND.group(m,"Auto Rend","Cast a rod to start the AOTS sequence. Changes your loadout.",()->{
   Flag.ATOM.row(m,"Hold Atomsplit","Hold Atomsplit while waiting for the bone to hit.");
   Flag.SPRAY.choose(m,"Debuff item","Use after Axe of the Shredded.","Hyperion","Ice Spray");
   Flag.TERM.choose(m,"Rend weapon","Select the weapon used to pull.","Bonemerang","Terminator");
   Number.SLOT.row(m,"Loadout slot containing your Rend armor.","");
   Number.SWAP.row(m,"Wait after the loadout slot appears."," ticks");
   Flag.P4.row(m,"Phase 4 only","When disabled, a rod cast can start Rend in any Kuudra phase.");
   Flag.DEBUG.row(m,"Rend status","Show sequence progress and abort reasons.");
  });
  Flag.CANNON.group(m,"Cannon Close","Manage Human Cannonball in the Perk Menu.",()->{
   Flag.CLOSE.row(m,"Close after purchase","Close the Perk Menu and suppress immediate reopen.");
   Flag.MIDDLE.row(m,"Middle click","Convert a normal left click on Human Cannonball to a middle click.");
  });
  Flag.WAND.group(m,"Auto Hollow Wand","Hold the wand when landing in phase 4. The first cast must be earlier.",()->{
   Flag.RAGING.choose(m,"Wand spell","Ichor uses left then right. Raging reverses the order.","Ichor","Raging");
   Number.FIRST.row(m,"Delay from landing to the first input."," ticks");
   Number.SECOND.row(m,"Delay from landing to the second input."," ticks");
  });
  Flag.CRATE.group(m,"Crate Aura","Interact with the nearest available supply crate during phase 1.",()->{
   Number.REACH.row(m,"Distance to the crate hitbox."," blocks");
   Flag.HOLD.row(m,"Hold use","Require the use button to start picking up a crate.");
   Flag.Y_CHECK.row(m,"Limit height","Stop interacting above the selected Y level.");
   Number.HEIGHT.row(m,"Highest allowed player position.","");
   Flag.ROD.row(m,"Require rod","Only interact when holding a fishing rod.");
   Flag.INSTANT.row(m,"Instant pickup","Bypass hold use during the opening 190 server ticks.");
   Flag.GROUND.row(m,"Ground only","Skip crates while airborne.");
   Flag.ANGLE.row(m,"Check view angle","Use the field of view below.");
   Number.FOV.row(m,"180 degrees covers the forward half of your view.","°");
  });
 }
 private static final Pattern PROGRESS=Pattern.compile("\\[\\|+\\]\\s*(\\d{1,3})%");
 private static final EquipmentSlot[] ARMOR={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
 private static Object world;
 private static boolean picking;
 private static int instant,armed,spell=-1,closeTicks;
 private static long suppressUntil;
 private static final RendSequence rend=new RendSequence();
 private static void reset(Object level){
  world=level;picking=false;instant=armed=closeTicks=0;spell=-1;suppressUntil=0;rend.stop();
 }
 static boolean busy(){return rend.busy()||spell>=0;}
 private static boolean ready(Minecraft m){
  return m.level!=null&&m.player!=null&&m.gameMode!=null&&m.getConnection()!=null&&m.isWindowActive()
   &&m.player.isAlive()&&!m.player.isSpectator()&&!m.isPaused()&&!Scout.active()&&!dev.targethealth.client.Extras.killed;
 }
 static void register(){
  ClientTickEvents.START_CLIENT_TICK.register(KuudraActions::tick);
  ClientReceiveMessageEvents.GAME.register(KuudraActions::message);
  ClientReceiveMessageEvents.GAME_CANCELED.register(KuudraActions::message);
  ScreenEvents.AFTER_INIT.register((m,screen,w,h)->{
   if(!(screen instanceof ContainerScreen c)||!perk(m))return;
   ScreenMouseEvents.allowMouseClick(c).register((s,e)->{
    if(!Flag.CANNON.on||!Flag.MIDDLE.on||e.button()!=1||!ready(m)||m.options.keyShift.isDown()||
       m.gui.screen()!=c||m.player.containerMenu!=c.getMenu()||!c.getMenu().getCarried().isEmpty()||!Waypoints.inHollow(m))return true;
    int x=(int)e.x()-(s.width-176)/2,y=(int)e.y()-(s.height-114-18*c.getMenu().getRowCount())/2;
    for(int i=0;i<9*c.getMenu().getRowCount();i++){
     var slot=c.getMenu().getSlot(i);
     if(x>=slot.x&&x<slot.x+16&&y>=slot.y&&y<slot.y+16&&slot.getItem().getHoverName().getString().contains("Human Cannonball")){
      m.gameMode.handleContainerInput(c.getMenu().containerId,i,2,ContainerInput.CLONE,m.player);
      return false;
     }
    }
    return true;
   });
  });
 }
 private static boolean perk(Minecraft m){
  return m.gui.screen() instanceof ContainerScreen c&&c.getTitle().getString().contains("Perk Menu");
 }
 private static void message(Component msg,boolean overlay){
  if(overlay||!(Flag.WAND.on||Flag.CRATE.on||Flag.CANNON.on||Flag.REND.on))return;
  var m=Minecraft.getInstance();
  if(m.level==null||m.player==null)return;
  if(world!=m.level)reset(m.level);
  String s=KuudraTiming.clean(msg.getString());
  if(s.contains(" > "))return;
  int phase=KuudraTiming.phaseOf(s);
  if(phase==0||phase==1)reset(m.level);
  if(Flag.CRATE.on){
   if(phase==1&&Flag.INSTANT.on)instant=190;
   if(s.contains("You retrieved some of Elle's supplies from the Lava!")||s.contains("You moved and the Chest slipped out of your hands!"))picking=false;
  }
  if(Flag.WAND.on&&s.startsWith("[NPC] Elle: POW! SURELY THAT'S IT!"))armed=200;
  if(Flag.CANNON.on&&Flag.CLOSE.on&&s.contains("You purchased Human Cannonball!")&&Waypoints.inHollow(m)){
   suppressUntil=System.nanoTime()+500000000L;
   if(perk(m))closeTicks=2;
  }
 }
 public static void progress(Component text){
  if(KuudraHud.phase()!=1||(!Flag.CRATE.on&&!PearlRoutes.enabled()))return;
  var match=PROGRESS.matcher(KuudraTiming.clean(text.getString()));
  if(match.find()){
   int percent=Integer.parseInt(match.group(1));
   if(Flag.CRATE.on)picking=percent<92;
   if(PearlRoutes.enabled())PearlRoutes.progress(percent);
  }
 }
 public static void cast(){
  if(!Flag.REND.on||rend.busy())return;
  var m=Minecraft.getInstance();
  if(!m.isSameThread()||!ready(m)||m.gui.screen()!=null||!Waypoints.inHollow(m)||
    (Flag.P4.on&&KuudraHud.phase()!=4))return;
  if(m.player.getMainHandItem().getHoverName().getString().toLowerCase(Locale.ROOT).contains("rod"))
   rend.start(Flag.ATOM.on,Flag.SPRAY.on,Flag.TERM.on,Number.SLOT.value,Number.SWAP.value,Flag.DEBUG.on);
 }
 public static void pulse(){
  if(instant>0)instant--;
  if(rend.busy())rend.pulse();
  if(!Flag.WAND.on||armed<=0&&spell<0)return;
  var m=Minecraft.getInstance();
  if(world!=m.level||!ready(m)){armed=0;spell=-1;return;}
  if(armed>0){
   armed--;
   double y=m.player.getY();
   var boss=KuudraHud.boss();
   if(y<5.9||y>6.1||boss==null||boss.getHealth()>25000||m.gui.screen()!=null)return;
   armed=0;
   if(Number.FIRST.value>=Number.SECOND.value)return;
   spell=0;
  }
  if(spell<0)return;
  if(m.gui.screen()!=null||!m.player.getMainHandItem().getHoverName().getString().contains("Hollow Wand")){spell=-1;return;}
  if(spell==Number.FIRST.value||spell==Number.SECOND.value){
   if((spell==Number.FIRST.value)!=Flag.RAGING.on){
    m.getConnection().send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,m.player.blockPosition(),Direction.DOWN));
   }else m.gameMode.useItem(m.player,InteractionHand.MAIN_HAND);
  }
  if(++spell>Number.SECOND.value)spell=-1;
 }
 private static void tick(Minecraft m){
  if(world!=m.level)reset(m.level);
  if(!Flag.WAND.on){armed=0;spell=-1;}
  if(!Flag.REND.on)rend.stop();
  if(!ready(m)){if(rend.busy()||armed>0||spell>=0)reset(m.level);return;}
  if(Flag.CANNON.on&&Flag.CLOSE.on){
   if(closeTicks>0&&--closeTicks==0)suppressUntil=System.nanoTime()+500000000L;
   if(suppressUntil!=0&&System.nanoTime()<suppressUntil&&perk(m))m.player.closeContainer();
  }
  if(rend.busy()){rend.tick(m);return;}
  if(!Flag.CRATE.on||KuudraHud.phase()!=1){picking=false;instant=0;return;}
  if(!picking&&m.gui.screen()==null)crate(m);
 }
 private static void crate(Minecraft m){
  var p=m.player;
  if(Flag.Y_CHECK.on&&p.getY()>Number.HEIGHT.value||Flag.HOLD.on&&instant<=1&&!m.options.keyUse.isDown()
     ||Flag.GROUND.on&&!p.onGround()||Flag.ROD.on&&p.getMainHandItem().getItem()!=Items.FISHING_ROD)return;
  Vec3 eye=p.getEyePosition(),forward=p.getLookAngle();
  double range=Number.REACH.value/10d,best=range*range,cos=Math.cos(Math.toRadians(Number.FOV.value/2d));
  Zombie target=null;
  outer:for(var z:m.level.getEntitiesOfClass(Zombie.class,p.getBoundingBox().inflate(range))){
   if(!z.isAlive()||z.getY()<60||z.getY()>78)continue;
   for(var slot:ARMOR)if(!z.getItemBySlot(slot).isEmpty())continue outer;
   double distance=z.getBoundingBox().distanceToSqr(eye);
   if(distance>=best)continue;
   if(Flag.ANGLE.on){
    var box=z.getBoundingBox();
    var near=new Vec3(Math.clamp(eye.x,box.minX,box.maxX),Math.clamp(eye.y,box.minY,box.maxY),Math.clamp(eye.z,box.minZ,box.maxZ));
    if(near.subtract(eye).normalize().dot(forward)+1e-10<cos)continue;
   }
   target=z;best=distance;
  }
  if(target!=null){
   var box=target.getBoundingBox();
   var center=box.getCenter();
   var hit=new EntityHitResult(target,box.clip(eye,center).orElse(center));
   m.gameMode.interact(p,target,hit,InteractionHand.MAIN_HAND);
  }
 }
}
