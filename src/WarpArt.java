package snowrain.ui;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.scores.DisplaySlot;
import nic.kuudra.Party;

public final class WarpArt {
 private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("snowrainplus","warp_art");
 private static final Identifier TIP=Identifier.fromNamespaceAndPath("snowrainplus","warp_tip");
 private static final String[][] tips={
  {"Trophy fishing is not worth the mp...", "unless you're Ichrxs."},
  {"Passwords are like toothbrushes, don't share 'em!", "NIC personnel will never ask you for your password."},
  {"If you get nervous and frontbone, don't worry.", "There's always next run."},
  {"Unbind your drop key unless you use", "the Wishing Well rend technique."},
  {"Make sure your hub fishing macro is complete before testing it out.", "Forced vacations aren't as fun as you think."}
 };
 private static final class Shuffle {
  final ArrayList<Integer> deck=new ArrayList<>();
  final int count;
  int previous=-1;
  Shuffle(int count){this.count=count;}
  int next(){
   if(deck.isEmpty()){
    for(int i=0;i<count;i++)deck.add(i);
    Collections.shuffle(deck);
    if(deck.getLast()==previous)Collections.swap(deck,0,count-1);
   }
   return previous=deck.removeLast();
  }
 }
 private static final Shuffle artDeck=new Shuffle(6),tipDeck=new Shuffle(tips.length);
 private static int alpha;
 private static double aspect,anchor;
 private static final int TW=1920,TH=186;
 private static NativeImage caption(int tip){
  var canvas=new java.awt.image.BufferedImage(TW,TH,java.awt.image.BufferedImage.TYPE_INT_ARGB);
  var g=canvas.createGraphics();
  try{
   g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
   var font=new java.awt.Font("Impact",java.awt.Font.PLAIN,62);
   if(font.getFamily().equals("Dialog"))font=new java.awt.Font("SansSerif",java.awt.Font.BOLD,60);
   int longest=0;
   for(String line:tips[tip])longest=Math.max(longest,g.getFontMetrics(font).stringWidth(line));
   g.setFont(font.deriveFont(font.getSize2D()*Math.min(1f,(TW-180f)/longest)));
   var fm=g.getFontMetrics();
   for(int i=0;i<2;i++){
    String line=tips[tip][i];
    int x=(TW-fm.stringWidth(line))/2,y=TH/2+(i*2-1)*42+(fm.getAscent()-fm.getDescent())/2;
    g.setColor(new java.awt.Color(0,0,0,145));g.drawString(line,x+2,y+3);
    g.setColor(java.awt.Color.WHITE);g.drawString(line,x,y);
   }
  }finally{g.dispose();}
  return pixels(canvas);
 }
 static NativeImage pixels(java.awt.image.BufferedImage image){
  int w=image.getWidth(),h=image.getHeight();
  var pixels=new NativeImage(w,h,false);
  int[] row=new int[w];
  for(int y=0;y<h;y++){
   image.getRGB(0,y,w,1,row,0,w);
   for(int x=0;x<w;x++)pixels.setPixel(x,y,row[x]);
  }
  return pixels;
 }
 private record Frame(NativeImage image,NativeImage tip){}
 private static boolean ready,pending;
 private static long seen,retry;
 private static final Transition warp=new Transition();
 private static net.minecraft.world.phys.Vec3 from;
 private static int levelId;

 static final class Transition {
  boolean active,loading;
  long started,arrived;
  void begin(long now){
   active=true;loading=false;started=now;arrived=0;
  }
  void terrain(long now){
   if(!active)begin(now);
   loading=true;arrived=0;
  }
  void update(long now,boolean moved){
   if(!active)return;
   if(loading||moved&&arrived==0){loading=false;arrived=now;}
   if(arrived!=0?now-arrived>=1250:now-started>=5000)active=false;
  }
  int opacity(long now){
   if(!active)return 0;
   if(arrived==0)return 255;
   double t=Math.clamp((now-arrived-1000)/250.0,0,1);
   return (int)Math.round(255*(1-t*t*(3-2*t)));
  }
 }

 static boolean isWarp(String raw){
  String command=raw.strip().toLowerCase(java.util.Locale.ROOT);
  if(command.startsWith("/"))command=command.substring(1);
  return switch(command){
   case "ravengard","play ravengard","hub","l","lobby","is","island","home","garden","warp","warpforge","dungeonhub","dh","skyblock","sb","evacuate","warpnether","warpcrimson" -> true;
   default -> command.startsWith("warp ")||command.startsWith("visit ")||command.startsWith("joininstance ");
  };
 }

 static void command(String raw){
  Minecraft m=Minecraft.getInstance();
  long now=Util.getMillis();
  if(Prefs.warpArt&&m.player!=null&&m.getCurrentServer()!=null&&Party.HOST.matcher(m.getCurrentServer().ip).matches()&&raw.strip().matches("(?i)/?(?:play +)?ravengard")){origin=m.getCurrentServer();seen=now;}
  if(!Prefs.warpArt||origin==null||origin!=m.getCurrentServer()||seen==0||now-seen>3000
     ||m.player==null||!isWarp(raw))return;
  from=m.player.position();levelId=System.identityHashCode(m.level);
  warp.begin(now);
  prepare(m,now);
 }

 static void message(net.minecraft.network.chat.Component text,boolean overlay){
  if(overlay||!warp.active||warp.loading||warp.arrived!=0)return;
  String line=text.getString().replaceAll("\u00a7.","").strip().toLowerCase(java.util.Locale.ROOT);
  if(line.startsWith("you cannot")||line.startsWith("you can't")||line.startsWith("you are already")
     ||line.startsWith("you don't have")||line.startsWith("you haven't unlocked")||line.startsWith("unknown command")
     ||line.startsWith("couldn't warp")||line.startsWith("you are sending commands too fast")
     ||line.startsWith("there was a problem")||line.startsWith("warp failed")||line.startsWith("you must wait")
     ||line.startsWith("this island is")||line.startsWith("you are not allowed"))warp.active=false;
 }
 private static net.minecraft.client.multiplayer.ServerData origin;
 private static LevelLoadingScreen screen;

 private static NativeImage decode(int index){
  try(var stream=WarpArt.class.getResourceAsStream("/assets/snowrainplus/loading/"+index+".png")){
   if(stream==null)return null;
   // ImageIO closes the image input stream after a successful read.
   var image=javax.imageio.ImageIO.read(new javax.imageio.stream.MemoryCacheImageInputStream(stream));
   return image==null?null:pixels(image);
  }catch(Exception e){return null;}
 }

 private static void prepare(Minecraft m,long now){
  if(ready||pending||now<retry)return;
  pending=true;
  int index=artDeck.next(),tip=tipDeck.next();
  CompletableFuture.supplyAsync(()->{
   var image=decode(index);
   if(image==null)return null;
   try{return new Frame(image,caption(tip));}
   catch(Throwable ex){image.close();throw ex;}
  }).whenCompleteAsync((frame,error)->{
   pending=false;
   if(frame==null){if(error!=null)org.slf4j.LoggerFactory.getLogger("NIC").warn("Loading screen failed",error);retry=Util.getMillis()+5000;return;}
   if(!Prefs.warpArt||origin==null){frame.image.close();frame.tip.close();return;}
   aspect=(double)frame.image.getWidth()/frame.image.getHeight();
   anchor=index==4?.07:index==5?.12:.5;
   m.getTextureManager().register(TEXTURE,new DynamicTexture(()->"NIC SkyBlock",frame.image));
   m.getTextureManager().register(TIP,new DynamicTexture(()->"NIC loading tip",frame.tip));
   ready=true;
  },m);
 }

 private static void release(Minecraft m){
  m.getTextureManager().release(TEXTURE);
  m.getTextureManager().release(TIP);
  ready=false;
 }
 static void tick(Minecraft m){
  long now=Util.getMillis();
  var server=m.getCurrentServer();
  if(Prefs.warpArt&&server==null&&m.gui.screen() instanceof LevelLoadingScreen terrain){
   startScreen(terrain,now);
   return;
  }
  if(!Prefs.warpArt||server==null||!Party.HOST.matcher(server.ip).matches()
     ||(origin!=null&&origin!=m.getCurrentServer())){
   if(ready)release(m);
   origin=null;warp.active=false;screen=null;ready=false;seen=0;alpha=0;return;
  }
  if(m.gui.screen() instanceof LevelLoadingScreen terrain){
   startScreen(terrain,now);
   return;
  }
  if(m.level==null||m.player==null)return;
  if(warp.active){
   warp.update(now,from!=null&&(levelId!=System.identityHashCode(m.level)||m.player.position().distanceToSqr(from)>256));
   if(!warp.active){
    if(ready&&warp.arrived!=0){release(m);}
    screen=null;from=null;
   }
  }
  var objective=m.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
  if(Chests.active()||objective!=null&&supportedTitle(objective.getDisplayName().getString())){
   origin=m.getCurrentServer();seen=now;
   prepare(m,now);
  }else if(objective!=null)seen=0;
 }

 static boolean supportedTitle(String raw){
  String title=raw.indexOf('\u00a7')<0?raw:raw.replaceAll("\u00a7.","");
  title=title.stripLeading();
  return title.regionMatches(true,0,"SKYBLOCK",0,8)||title.regionMatches(true,0,"RAVENGARD",0,9);
 }

 private static void startScreen(LevelLoadingScreen current,long now){
  if(current==screen||origin==null)return;
  if(!warp.active&&(seen==0||now-seen>3000))return;
  screen=current;
  warp.terrain(now);
 }

 public static void loading(LevelLoadingScreen current,GuiGraphicsExtractor g){
  Minecraft m=Minecraft.getInstance();
  long now=Util.getMillis();
  if(!Prefs.warpArt)return;
  var server=m.getCurrentServer();
  if(server!=null&&Party.HOST.matcher(server.ip).matches()&&m.getResourceManager().getNamespaces().contains("hypixel_ravengard")){
   origin=server;seen=now;
   prepare(m,now);
  }
  if(origin==null||(server!=null&&origin!=server))return;
  startScreen(current,now);
  if(current==screen)render(m,g,now);
 }

 private static void render(Minecraft m,GuiGraphicsExtractor g,long now){
  if(!ready)return;
  alpha=warp.opacity(now);
  if(alpha==0)return;
  draw(g,alpha);
  int w=g.guiWidth(),h=g.guiHeight();
  int tw=Math.min(w,Math.round(h*16f/9)),th=Math.round(tw*(float)TH/TW);
  int y=h-th;
  g.fill(0,y,w,h,(alpha*163/255)<<24);
  g.blit(RenderPipelines.GUI_TEXTURED,TIP,(w-tw)/2,y,0,0,tw,th,tw,th,alpha<<24|0xffffff);
  if(alpha>10){
   for(int i=0;i<3;i++){
    int size=Math.max(1,tw/212),x=w-(7-i*2)*size;
    int a=(now/220)%3==i?alpha:alpha/3;
    g.fill(x,h-3*size,x+size,h-2*size,a<<24|0xffffff);
   }
  }
 }
 static void fade(Minecraft m,GuiGraphicsExtractor g){
  if(!warp.active||!Prefs.warpArt||m.gui.screen()!=null||origin!=m.getCurrentServer())return;
  render(m,g,Util.getMillis());
 }

 private static void draw(GuiGraphicsExtractor g,int a){
  int w=g.guiWidth(),h=g.guiHeight();
  int width=Math.max(w,(int)Math.ceil(h*aspect)),height=Math.max(h,(int)Math.ceil(w/aspect));
  g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,(w-width)/2,(int)Math.round((h-height)*anchor),0,0,width,height,width,height,a<<24|0xffffff);
 }
}
