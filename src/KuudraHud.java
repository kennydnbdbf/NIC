package snowrain.ui;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import nic.kuudra.Waypoints;

public final class KuudraHud {
 private static final net.minecraft.resources.Identifier LOGO=net.minecraft.resources.Identifier.fromNamespaceAndPath("snowrainplus","icon.png");
 private enum Option {
  BUILD, EATEN, TICKS, STUN, THROUGH, RATS, EXPAND, BONE, JOY, REND;
  boolean active;
  void row(Menu m,String name,String hint){m.add(this==BUILD?Menu.P2:Menu.P3,name,hint,active,()->active=!active);}
  void group(Menu m,String name,String hint,Runnable children){
   m.group(switch(this){case RATS->Menu.P1;case BONE,REND->Menu.P4;default->Menu.P3;},name,name,hint,active,()->active=!active,children);
  }
 }
 private static int window=300,expansion=5,style=2;
 private static final String[] styles={"Filled","Outline","Both"};
 static void settings(Menu m){
  PearlRoutes.settings(m);
  Option.RATS.group(m,"Rat hitboxes","Highlight the small zombies in Kuudra.",()->{
   m.add(26,"Rat box style","Choose the fill and outline.",styles[style],()->style=(style+1)%3);
   Option.EXPAND.row(m,"Expand rat hitboxes","Increase the client-side hitbox by the amount below.");
   m.add(26,"Rat expansion","Extra width per side and extra height in blocks.",String.valueOf(expansion/10d),()->expansion=(expansion+1)%21);
  });
  Option.BUILD.row(m,"Build progress HUD","Total progress across all six Ballista piles.");
  Option.EATEN.group(m,"Eaten timer","Countdown from the final cannon title and blindness.",()->
   Option.TICKS.row(m,"Eaten in ticks","Use server ticks instead of seconds."));
  Option.STUN.group(m,"Stun waypoints","Mark the supply block before and after entering Kuudra.",()->
   Option.THROUGH.row(m,"Stun through walls","Show the supply block even when obstructed."));
  Option.BONE.group(m,"Backbone timer","Track Bonemerang timing and cue the Rend window.",()->
   Option.JOY.row(m,"Joy mode","Wait 24 server ticks instead of 22."));
  Option.REND.group(m,"Rend pull tracker","Estimate who pulled from recent swings and the boss health drop.",()->
   m.add(26,"Rend swing window","How long a swing can count toward a pull.",window+" ms",()->window=window==2000?100:window+100));
 }
 static void preview(Hd h,Hot hot,int page){
  var theme=Styles.current();
  h.rect(0,0,480,672,theme.side());
  h.text(Menu.category(page),35,44,26,true,theme.text());
  h.text("Select a sample to open its settings.",35,86,17,false,theme.muted());
  String[] rows={"Build progress HUD","Eaten timer","Backbone timer"};
  String[] labels={"Ballista","Eaten in","Backbone"};
  String[] values={"72%",Option.TICKS.active?"8 ticks":"0.40 s","90%"};
  double[] fraction={.72,8/27d,.9};
  int[] colors={Styles.visible(theme.accent(),theme.page()),0xffff856e,0xff75ecad};
  for(int i=0;i<3;i++){
   if(page!=Menu.P2+i)continue;
   int y=150;
   h.text(rows[i],35,y,17,true,theme.muted());
   if(i==2){
    h.text("[",120,y+40,24,true,0xffffffff);
    for(int k=0;k<20;k++)h.text("|",132+k*11,y+40,24,true,k<11?0xffff5555:0xffaaaaaa);
    h.text("]",352,y+40,24,true,0xffffffff);
    h.center("54%",240,y+82,22,false,0xffffffff);
    hot.add(rows[i],34,y,412,119);
    continue;
   }
   int left=i==1?124:52;
   if(i==1&&Menu.WITHER!=null)h.g.drawImage(Menu.WITHER,50,y+41,62,62,null);
   double w=h.width(labels[i],22,true);
   double x=i==1?left:240-(w+10+h.width(values[i],22,true))/2;
   int top=y+(i==1?58:48);
   h.text(labels[i],x,top,22,true,theme.text());
   h.text(values[i],x+w+10,top,22,true,colors[i]);
   if(i!=1){
    h.rect(left,y+90,(428-left),9,theme.line());
    h.rect(left,y+90,(428-left)*fraction[i],9,colors[i]);
   }
   hot.add(rows[i],34,y,412,119);
  }
  if(page!=Menu.P4)return;
  h.text("Rend pull tracker",35,310,17,true,theme.muted());
  h.text("Rend · Player  42.24M  1.65s",35,344,21,true,theme.text());
  hot.add("Rend pull tracker",34,308,412,72);
 }
 static void load(Properties p){
  PearlRoutes.load(p);KuudraStats.load(p);
  for(var o:Option.values())o.active=Boolean.parseBoolean(p.getProperty("kuudra.hud."+o.name()));
  window=Alerts.number(p,"kuudra.hud.swing",300,100,2000)/100*100;
  expansion=Alerts.number(p,"kuudra.hud.expansion",5,0,20);
  style=Alerts.number(p,"kuudra.hud.ratStyle",2,0,2);
 }
 static void save(Properties p){
  PearlRoutes.save(p);KuudraStats.save(p);
  for(var o:Option.values())p.setProperty("kuudra.hud."+o.name(),""+o.active);
  p.setProperty("kuudra.hud.swing",""+window);
  p.setProperty("kuudra.hud.expansion",""+expansion);
  p.setProperty("kuudra.hud.ratStyle",""+style);
 }
 private static Object world;
 private static KuudraTiming t=new KuudraTiming();
 private static boolean hollow,belly;
 private static int missing;
 private static MagmaCube boss;
 private static final List<Zombie> rats=new ArrayList<>();
 private static final Map<Zombie,AABB> expanded=new IdentityHashMap<>();
 private static final Vec3 enter=new Vec3(-161,49,-186),target=new Vec3(-168,27,-169);
 private static long now(){return System.nanoTime()/1000000;}
 public static int phase(){return hollow?t.phase:0;}
 public static boolean inBelly(){return hollow&&belly;}
 public static MagmaCube boss(){return hollow&&boss!=null&&!boss.isRemoved()?boss:null;}
 public static void register(){
  ClientTickEvents.START_CLIENT_TICK.register(KuudraHud::tick);
  ClientReceiveMessageEvents.GAME.register(KuudraHud::message);
  ClientReceiveMessageEvents.GAME_CANCELED.register(KuudraHud::message);
 }
 private static void reset(Object level){
  PearlRoutes.reset();
  restore();rats.clear();world=level;boss=null;hollow=belly=false;missing=0;t=new KuudraTiming();
 }
 private static void message(Component msg,boolean overlay){
  if(overlay)return;
  KuudraStats.message(Minecraft.getInstance(),msg.getString());
  int phase=KuudraTiming.phaseOf(msg.getString());
  if(phase<0)return;
  var m=Minecraft.getInstance();
  if(m.level==null||m.player==null)return;
  if(world!=m.level)reset(m.level);
  // A sidebar can be rebuilt in the same tick as a phase announcement.
  // Keep the new phase while visibility and interactions still require the location.
  if(phase<=1)reset(m.level);
  hollow=Waypoints.inHollow(m);
  if(phase!=3){belly=false;t.eaten=-1;}
  t.phase=phase;
 }
 private static void restore(){
  expanded.forEach((rat,box)->{
   if(!rat.isRemoved()&&rat.getBoundingBox()==box)rat.setBoundingBox(rat.getDimensions(rat.getPose()).makeBoundingBox(rat.position()));
  });
  expanded.clear();
 }
 private static void tick(Minecraft m){
  if(world!=m.level)reset(m.level);
  var p=m.player;
  if(m.level==null||p==null)return;
  if(p.tickCount%10==0){
   boolean here=Waypoints.inHollow(m);
   if(here)missing=0;
   else{
    restore();rats.clear();
    if(t.phase!=0&&++missing>=6)reset(m.level);
   }
   hollow=here;
  }
  if(!hollow)return;
  if(t.phase==4&&Option.REND.active){
   if(Math.round(p.getY())<10&&t.landed==0)t.landed=now();
   for(var q:m.level.players())if(q.isSwinging())t.swings.put(q.getGameProfile().name(),now());
  }
  if(!Option.RATS.active||!Option.EXPAND.active||expansion==0)restore();
  else expanded.keySet().removeIf(Zombie::isRemoved);
  rats.clear();
  boolean build=Option.BUILD.active&&t.phase==2;
  boolean findBoss=t.phase>0&&boss()==null;
  if(!findBoss&&!build&&!Option.RATS.active)return;
  for(var entity:m.level.entitiesForRendering()){
   if(findBoss&&entity instanceof MagmaCube cube&&cube.getSize()==30&&cube.getAttributeBaseValue(Attributes.MAX_HEALTH)==100000)boss=cube;
   if(build&&entity instanceof ArmorStand stand&&stand.getCustomName()!=null)
    t.pile(stand.getX(),stand.getZ(),stand.getCustomName().getString());
   if(Option.RATS.active&&entity instanceof Zombie rat&&Math.abs(rat.getBbHeight()-.975)<.01){
    rats.add(rat);
    if(Option.EXPAND.active&&expansion>0){
     double d=expansion/10d,w=.15+d;
     var box=new AABB(-w,0,-w,w,.975+d,w).move(rat.position());
     rat.setBoundingBox(box);expanded.put(rat,box);
    }
   }
  }
 }
 public static void countdown(Component text){
  if(Option.EATEN.active&&phase()==3&&KuudraTiming.clean(text.getString()).equals("1"))t.eaten=t.eatenTotal=27;
 }
 public static void blind(int entityId){
  var p=Minecraft.getInstance().player;
  if(phase()==3&&Option.EATEN.active&&p!=null&&entityId==p.getId())t.eaten=t.eatenTotal=9;
 }
 public static void teleport(Vec3 pos){if(phase()==3&&enter.equals(pos))belly=true;}
 public static void throwBone(){
  if(!Option.BONE.active||phase()==0)return;
  var m=Minecraft.getInstance();
  if(!m.isSameThread()||m.player==null)return;
  var name=m.player.getMainHandItem().getHoverName().getString();
  if(name.toLowerCase(Locale.ROOT).contains("bonemerang"))t.startBone(Option.JOY.active);
 }
 private static void notice(Minecraft m,String text){
  m.gui.hud.getChat().addClientSystemMessage(Component.literal("NIC  ").withColor(Prefs.accent()&0xffffff).append(Component.literal(text).withColor(0xe5f5ff)));
 }
 public static void serverTick(){
  if(!hollow||!t.tick()||!Option.BONE.active)return;
  var m=Minecraft.getInstance();var p=m.player;
  if(p==null)return;
  p.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP,.45f,1.3f);
  var hand=p.getMainHandItem();var head=p.getItemBySlot(EquipmentSlot.HEAD);
  notice(m,"Backbone · "+(t.boneTotal/20d)+"s · "+(hand.isEmpty()?"Empty hand":hand.getHoverName().getString())+" / "+(head.isEmpty()?"No helmet":head.getHoverName().getString()));
 }
 public static void health(int id){
  if(!Option.REND.active||boss()==null||id!=boss.getId())return;
  var m=Minecraft.getInstance();
  if(phase()!=4){t.health=boss.getHealth();return;}
  if(m.player==null||m.player.getY()>30)return;
  String result=t.pull(boss.getHealth(),now(),window);
  if(result!=null)notice(m,result);
 }
 static void sample(GuiGraphicsExtractor g,RavenWidget panel){
  var m=Minecraft.getInstance();
  switch(panel){
   case SPLITS,SUPPLIES->KuudraStats.panel(g,panel,true);
   case BUILD->bar(m,g,panel,"Build progress","72%",.72f,Styles.current().accent());
   case EATEN->bar(m,g,panel,"Eaten in",Option.TICKS.active?"8 ticks":"0.40 s",8/27f,0xffff856e);
   case BACKBONE->backbone(m,g,10,false);
   default->throw new IllegalArgumentException(panel.name());
  }
 }
 private static void backbone(Minecraft m,GuiGraphicsExtractor g,int remaining,boolean rend){
  var b=RavenWidget.BACKBONE.preview(g.guiWidth(),g.guiHeight());
  var pose=g.pose();pose.pushMatrix();
  try{
   pose.translate((float)b.x(),(float)b.y());pose.scale(b.scale(),b.scale());
   if(rend){
    pose.scale(2f,2f);
    g.text(m.font,"\u00a7a\u00a7lREND!",0,0,0xffffffff);
    return;
   }
   double progress=Math.clamp((22-remaining)/22d,0d,1d);
   int filled=(int)Math.round(progress*20);
   String color=progress>.85?"\u00a7a":progress>.6?"\u00a76":"\u00a7c";
   String line="\u00a7f\u00a7l[\u00a7r"+color+"\u00a7l"+"|".repeat(filled)
       +"\u00a77\u00a7l"+"|".repeat(20-filled)+"\u00a7f\u00a7l]";
   String percent=(int)(progress*100)+"%";
   int width=m.font.width(line);
   g.text(m.font,line,0,0,0xffffffff);
   g.text(m.font,percent,(width-m.font.width(percent))/2,15,0xffffffff);
  }finally{pose.popMatrix();}
 }
 private static void bar(Minecraft m,GuiGraphicsExtractor g,RavenWidget panel,String name,String value,float fraction,int color){
  var b=panel.preview(g.guiWidth(),g.guiHeight());
  var pose=g.pose();pose.pushMatrix();
  try{
   pose.translate((float)b.x(),(float)b.y());pose.scale(b.scale(),b.scale());
   boolean eaten=panel==RavenWidget.EATEN;
   int left=eaten?27:5;
   if(eaten)g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,LOGO,3,0,0,0,21,21,21,21);
   if(!eaten){
    g.fill(left,15,123,18,0x77586170);
    g.fill(left,15,left+Math.round((123-left)*fraction),18,color);
   }
   int offset=m.font.width(name)+4;
   int x=eaten?left:(128-offset-m.font.width(value))/2;
   g.text(m.font,name,x,eaten?7:4,0xffffffff,true);
   g.text(m.font,value,x+offset,eaten?7:4,color,true);
  }finally{pose.popMatrix();}
 }
 public static void draw(Minecraft m,GuiGraphicsExtractor g){
  if(!hollow||m.level==null||world!=m.level||m.player==null||m.gui.screen()!=null)return;
  int accent=Styles.current().accent();
  if(t.phase==1)PearlRoutes.draw(m,g);
  if(Option.BUILD.active&&t.phase==2)bar(m,g,RavenWidget.BUILD,"Ballista",t.build+"%",t.build/100f,accent);
  if(Option.EATEN.active&&t.eaten>=0&&t.phase==3){
   String value=Option.TICKS.active?t.eaten+" ticks":String.format(Locale.ROOT,"%.2f s",t.eaten*.05);
   bar(m,g,RavenWidget.EATEN,"Eaten in",value,t.eaten/(float)t.eatenTotal,t.eaten<=9?0xffff856e:accent);
  }
  if(Option.BONE.active&&(t.bone>0||t.rend>0)){
   backbone(m,g,t.bone,t.rend>0);
  }
  if(Option.STUN.active&&phase()==3){
   var pos=belly?target:m.player.position().add(target.subtract(enter));
   var box=new AABB(pos,pos.add(1,1,1));
   if(Option.THROUGH.active||visible(m,box))KuudraBoxes.draw(m,g,box,accent,2);
  }
  if(Option.RATS.active)for(var rat:rats)if(!rat.isRemoved())KuudraBoxes.draw(m,g,rat.getBoundingBox(),0xff6bf2a5,style);
 }
 private static boolean visible(Minecraft m,AABB box){
  var hit=m.level.clip(new ClipContext(m.gameRenderer.mainCamera().position(),box.getCenter(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,m.player));
  return hit.getType()==HitResult.Type.MISS||box.inflate(.01).contains(hit.getLocation());
 }
}
