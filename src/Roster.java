package snowrain.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.fabricmc.fabric.api.client.command.v2.*;
import java.util.*;

public final class Roster {
 static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("NIC/Roster");
 static final HudConfig cfg=HudConfig.load();
 static final PlayerTracker tracker=new PlayerTracker(cfg);
 static boolean request,dirty,held,menuHeld;
 static int delay;
 static Object level;
 static Object levelWorld;
 static int scan;
 public static net.minecraft.network.chat.Component tabName(net.minecraft.client.multiplayer.PlayerInfo info,net.minecraft.network.chat.Component original){
  if(!cfg.tabLevels||!playing(Minecraft.getInstance().level,System.nanoTime()))return original;
  Integer n=tracker.levels.get(info.getProfile().id());
  if(n==null||tracker.parser.findLevel(cfg,TextParser.withoutName(net.minecraft.ChatFormatting.stripFormatting(original.getString()),info.getProfile().name()))!=null)return original;
  return net.minecraft.network.chat.Component.empty().append(net.minecraft.network.chat.Component.literal("[Lv "+n+"] ").withColor(0xffcd62)).append(original);
 }
 static Object matchLevel;
 static long startTime;
 static void signal(Object world,String text,String self,long now){
  String line=Loot.clean(text);
  if(line.equals("The game starts in 1 second!")){
   matchLevel=world;startTime=now+1_000_000_000L;
  }else if(line.equals("You have escaped!")||line.startsWith(self+" was defeated by ")||
    line.startsWith(self+" has escaped with ")||line.startsWith("Sending you to ")||
    line.startsWith("Run saved to your Expedition Journal")||line.startsWith("The game starts in "))matchLevel=null;
 }
 static boolean playing(Object world,long now){
  return world!=null&&matchLevel==world&&now-startTime>=0;
 }
 static void message(net.minecraft.network.chat.Component msg,boolean overlay){
  Minecraft m=Minecraft.getInstance();
  if(overlay||m.player==null||!Chests.active())return;
  if(Loot.clean(msg.getString()).startsWith("The game starts in ")){
   if(levelWorld!=m.level){levelWorld=m.level;tracker.levels.clear();}
   tracker.capture(m);
  }
  MatchRewards.RAVEN.message(m.level,Loot.clean(msg.getString()),m.getUser().getName(),System.currentTimeMillis());
  signal(m.level,msg.getString(),m.getUser().getName(),System.nanoTime());
  if(active(m))tracker.onChat(msg);
 }
 static boolean active(Minecraft m){
  return cfg.enabled&&m.player!=null&&Chests.active()&&playing(m.level,System.nanoTime())&&!m.player.isSpectator()&&!m.player.isDeadOrDying();
 }
 static void save(){if(dirty){cfg.save();dirty=false;delay=0;}}
 static void register(){
  ClientCommandRegistrationCallback.EVENT.register((d,r)->d.register(ClientCommands.literal("ravenhud").executes(c->{request=true;return 1;})));
  net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register(Roster::message);
  net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME_CANCELED.register(Roster::message);
  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(m->{
   if(m.level!=matchLevel||m.player==null||!Chests.active()||m.player.isDeadOrDying()||m.player.isSpectator())matchLevel=null;
   boolean down=Prefs.valid(Prefs.rosterKey)&&com.mojang.blaze3d.platform.InputConstants.isKeyDown(Prefs.rosterKey);
   boolean menuDown=Prefs.valid(Prefs.rosterMenu)&&com.mojang.blaze3d.platform.InputConstants.isKeyDown(Prefs.rosterMenu);
   if(m.player!=null&&m.gui.screen()==null&&m.isWindowActive()){
    if(down&&!held&&Chests.active()&&playing(m.level,System.nanoTime())){cfg.enabled=!cfg.enabled;dirty=true;save();}
    if(menuDown&&!menuHeld)request=true;
   }
   held=down;menuHeld=menuDown;
   if(request&&m.gui.screen()==null){request=false;Menu menu=new Menu();m.gui.setScreen(menu);menu.navigate(15);}
   if(levelWorld!=m.level||!Chests.active()){levelWorld=m.level;tracker.levels.clear();scan=0;}
   if(cfg.tabLevels&&matchLevel!=null&&!active(m)&&--scan<=0){tracker.capture(m);scan=10;}
   Object current=active(m)?m.level:null;
   if(current!=level){tracker.clear();level=current;delay=0;}
   if(current!=null&&--delay<=0){delay=cfg.refreshTicks;tracker.tick(m);}
  });
 }
 static void draw(Minecraft m,GuiGraphicsExtractor g){
  if(active(m)&&level==m.level&&m.gui.screen()==null&&!(cfg.hideWithTab&&m.options.keyPlayerList.isDown())&&!tracker.visiblePlayers().isEmpty())
   HudRenderer.render(g,cfg,tracker.visiblePlayers(),tracker.aliveCount());
 }
 static void preview(GuiGraphicsExtractor g){
  var rows=new ArrayList<TrackedPlayer>();
  for(String name:List.of("Necron","Solstice","Echo")){
   int i=rows.size();
   var p=new TrackedPlayer(new UUID(0,i),name);
   if(i<cfg.classes.size())p.playerClass=cfg.classes.get(i);
   p.teammate=i==1;p.self=i==0;p.level=45-i*8;p.health=165-i*40;p.distance=i*13f;
   p.gear=new net.minecraft.world.item.ItemStack[cfg.gearSlots.size()];
   if(Minecraft.getInstance().level!=null)for(int j=0;j<p.gear.length;j++)p.gear[j]=new net.minecraft.world.item.ItemStack(switch(cfg.gearSlots.get(j)){
    case "HEAD"->net.minecraft.world.item.Items.GOLDEN_HELMET;
    case "CHEST"->net.minecraft.world.item.Items.IRON_CHESTPLATE;
    case "LEGS"->net.minecraft.world.item.Items.IRON_LEGGINGS;
    case "FEET"->net.minecraft.world.item.Items.LEATHER_BOOTS;
    case "MAINHAND"->net.minecraft.world.item.Items.DIAMOND_SWORD;
    default->net.minecraft.world.item.Items.SHIELD;});
   rows.add(p);
  }
  HudRenderer.render(g,cfg,rows.subList(0,Math.min(cfg.maxRows,3)),-1);
 }
}
