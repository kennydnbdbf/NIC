package snowrain.ui;
import java.util.*;
import java.util.regex.*;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.scores.*;
import nic.kuudra.Waypoints;

final class KuudraStats {
 static RunBook book=new RunBook(null);
 static String account="";
 static long session=System.currentTimeMillis(),lastReward;
 static int firstClaim,seenTier,claimTier;
 static long seenAt;
 static final int[] px={-106,-110,-106,-98,-94,-98},pz={-113,-106,-99,-99,-106,-113};
 static final String[] names={"X","Cannon","Slash","Equals","Triangle","Shop"};
 static final boolean[] delivered=new boolean[6];
 static boolean reading,paid,here;
 static final Map<String,Integer> items=new LinkedHashMap<>();
 static final Pattern ITEM=Pattern.compile("^([\\p{L}][\\p{L}0-9 '()✪✦!\\-]{0,80}?)(?: x([0-9,]+))?$");
 static final Pattern TIER=Pattern.compile("\\(T([1-5])\\)");
 static boolean pbSound;
 static boolean record=true,splits=true,supply=true,profit=true,preview=true;
 static long now(){return System.nanoTime()/1000000;}
 static boolean server(Minecraft m){
  var s=m.getCurrentServer();
  return s!=null&&nic.kuudra.Party.HOST.matcher(s.ip).matches()&&m.player!=null&&m.level!=null;
 }
 static void load(Properties p){
  pbSound=Boolean.parseBoolean(p.getProperty("stats.pbSound","false"));
  record=Boolean.parseBoolean(p.getProperty("stats.record","true"));
  splits=Boolean.parseBoolean(p.getProperty("stats.splits","true"));
  supply=Boolean.parseBoolean(p.getProperty("stats.supply","true"));
  profit=Boolean.parseBoolean(p.getProperty("stats.profit","true"));
  preview=Boolean.parseBoolean(p.getProperty("stats.preview","true"));
  KuudraMarket.online=Boolean.parseBoolean(p.getProperty("stats.market","false"));
  KuudraMarket.offers=Boolean.parseBoolean(p.getProperty("stats.offers","false"));
 }
 static void save(Properties p){
  p.setProperty("stats.pbSound",""+pbSound);
  p.setProperty("stats.record",""+record);p.setProperty("stats.splits",""+splits);
  p.setProperty("stats.supply",""+supply);p.setProperty("stats.profit",""+profit);
  p.setProperty("stats.preview",""+preview);p.setProperty("stats.market",""+KuudraMarket.online);
  p.setProperty("stats.offers",""+KuudraMarket.offers);
 }
 static void register(){
  ClientPlayConnectionEvents.DISCONNECT.register((h,m)->leave());
  ClientTickEvents.END_CLIENT_TICK.register(KuudraStats::tick);
  ScreenEvents.AFTER_INIT.register((m,s,w,h)->{
   if(s instanceof ContainerScreen c){
    String[] quote={null};
    ScreenEvents.afterTick(s).register(screen->{
     if(!profit||!server(m)){quote[0]=null;return;}
     if(m.player.tickCount%4==0||quote[0]==null)quote[0]=chest(c);
    });
    ScreenEvents.afterExtract(s).register((screen,g,x,y,t)->{
     if(preview&&profit&&quote[0]!=null&&!quote[0].isBlank())
      g.centeredText(m.font,quote[0],g.guiWidth()/2,6,0xffffce72);
    });
   }
  });
 }
 static void leave(){flush();book.end("Left",now());book.tier=0;book.awaiting=false;here=false;seenAt=0;}
 static void account(Minecraft m){
  String key=m.player.getUUID().toString();
  if(key.equals(account))return;
  leave();account=key;book=new RunBook(Path.of("config","necroniscool","kuudra",key));
  firstClaim=book.claims.size();session=System.currentTimeMillis();KuudraMarket.load();
 }
 static void tick(Minecraft m){
  if(!server(m))return;
  account(m);
  if(reading&&now()-lastReward>800)flush();
  if((book.phase==5||book.phase==6)&&m.player.getY()<10)book.advance(7,now());
  if(m.player.tickCount%10!=0)return;
  here=Waypoints.inHollow(m);
  if(profit&&(here||reading))KuudraMarket.refresh();
  if(book.phase==0)return;
  if(now()-book.start>1800000){book.end("Left",now());return;}
  if(!here)return;
  var board=m.level.getScoreboard();
  var obj=board.getDisplayObjective(DisplaySlot.SIDEBAR);
  if(obj!=null)for(var e:board.listPlayerScores(obj)){
   String text=PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()),e.ownerName()).getString();
   var match=TIER.matcher(text+" "+(e.display()==null?"":e.display().getString()));
   if(match.find()){book.tier=Integer.parseInt(match.group(1));break;}
  }
  var seen=new TreeSet<String>();
  for(var player:m.level.players()){
   String name=player.getGameProfile().name();
   if(name.matches("\\w{1,16}")&&m.getConnection()!=null&&m.getConnection().getPlayerInfo(player.getUUID())!=null)seen.add(name);
  }
  if(seen.size()<=4&&seen.contains(book.self)&&seen.stream().filter(n->!book.team.contains(n)).count()+book.team.size()<=4)book.team.addAll(seen);
 }
 static void message(Minecraft m,String raw){
  if(!server(m)||(!record&&!profit))return;
  account(m);
  for(String part:raw.replace("\\n","\n").split("\\R",-1)){
   String line=KuudraTiming.clean(part);
   if(profit)reward(line,now());
   if(!record)continue;
   int before=book.delivered;long start=book.start;
   long previous=book.pbUntil;
   book.message(line,m.getUser().getName(),now());
   if(pbSound&&book.pbUntil>previous&&book.pbUntil>now())
    m.player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,.25f,1.25f);
   if(start!=book.start)Arrays.fill(delivered,false);
   if(book.delivered>before){
    var d=RunBook.DELIVERY.matcher(line);
    if(d.matches())for(var player:m.level.players()){
     if(!player.getGameProfile().name().equals(d.group(1)))continue;
     int best=-1;double distance=16;
     for(int i=0;i<6;i++){
      double sq=Math.pow(player.getX()-px[i],2)+Math.pow(player.getZ()-pz[i],2);
      if(sq<distance){best=i;distance=sq;}
     }
     if(best>=0)delivered[best]=true;
    }
   }
  }
 }
 static void reward(String line,long time){
  if(line.equals("PAID CHEST REWARDS")||line.equals("FREE CHEST REWARDS")){
   flush();paid=line.startsWith("PAID");claimTier=seenAt!=0&&time>=seenAt&&time-seenAt<4000?seenTier:0;seenAt=0;reading=true;lastReward=time;KuudraMarket.refresh();return;
  }
  if(!reading)return;
  var matcher=ITEM.matcher(line);
  if(time-lastReward>800||line.isEmpty()||!matcher.matches()||items.size()>=24){flush();return;}
  try{
   int count=matcher.group(2)==null?1:Integer.parseInt(matcher.group(2).replace(",",""));
   if(count>0&&count<=100000)items.merge(matcher.group(1),count,Integer::sum);
  }catch(NumberFormatException ignored){}
  lastReward=time;
 }
 static void flush(){
  if(reading)book.claim(KuudraMarket.estimate(items,paid,claimTier));
  items.clear();reading=false;
 }
 static String chest(ContainerScreen c){
  String title=KuudraTiming.clean(c.getTitle().getString());
  String lower=title.toLowerCase(Locale.ROOT);
  if(!lower.contains("paid chest")&&!lower.contains("free chest")&&!lower.contains("kuudra chest"))return "";
  KuudraMarket.refresh();
  int tier=0;
  for(int i=1;i<=5;i++)if(lower.contains(RunBook.tiers[i].toLowerCase(Locale.ROOT)))tier=i;
  var menu=c.getMenu();
  var loot=new HashMap<String,Integer>();boolean key=false,free=lower.contains("free");
  for(int i=0;i<menu.getRowCount()*9;i++){
   var stack=menu.getSlot(i).getItem();if(stack.isEmpty())continue;
   String name=KuudraTiming.clean(stack.getHoverName().getString());
   var lore=stack.get(DataComponents.LORE);
   if(lore!=null)for(var l:lore.lines()){
    String text=KuudraTiming.clean(l.getString());
    if(text.contains("Kuudra Key")){
     key=true;
     for(int k=1;k<=5;k++)if(text.contains(RunBook.tiers[k]))tier=k;
    }
    if(name.equals("Enchanted Book")&&text.matches(".+ [IVX]+"))name+=" ("+text+")";
   }
   if(!name.isBlank()&&KuudraMarket.price(name)>=0&&!name.contains("Key"))loot.merge(name,stack.getCount(),Integer::sum);
  }
  if(!key&&!free)return "";
  if(key){seenAt=now();seenTier=tier;}
  if(loot.isEmpty()||!preview)return "";
  var q=KuudraMarket.estimate(loot,!free,tier);
  return "Priced loot "+money(q.gross())+"  /  "+(q.costKnown()?"Est. net "+money(q.net()):"Cost unknown");

 }
 static String money(long n){return String.format(Locale.ROOT,"%,d",n);}
 static String sec(long n){return n<=0?"—":String.format(Locale.ROOT,"%.2fs",n/1000d);}
 static void draw(Minecraft m,GuiGraphicsExtractor g){
  if(!record||m.player==null||m.gui.screen()!=null||!here)return;
  if(splits&&(book.phase>0||book.pbUntil>now()))panel(g,RavenWidget.SPLITS,false);
  if(supply&&(book.phase>0||book.lastEnd>0&&now()-book.lastEnd<5000))panel(g,RavenWidget.SUPPLIES,false);
 }
 static void panel(GuiGraphicsExtractor g,RavenWidget widget,boolean sample){
  var b=widget.preview(g.guiWidth(),g.guiHeight());var f=Minecraft.getInstance().font;
  var p=g.pose();p.pushMatrix();
  try{
   p.translate((float)b.x(),(float)b.y());p.scale(b.scale(),b.scale());
   var theme=Styles.current();
   int accent=theme.accent(),white=theme.text(),muted=theme.muted();
   if(widget==RavenWidget.SUPPLIES){
    int n=sample?4:book.delivered;
    g.text(f,"Supply Times  ["+n+"/6]",2,1,accent,true);
    int y=15;
    if(n==0){
     long remaining=8850-(now()-book.start);
     g.text(f,remaining>0?"Spawning in "+sec(remaining):"Waiting for supplies",2,y,white,true);
    }
    for(var e:sample?examples:book.deliveries){
     String s=placement(e);
     int right=146-f.width(s);
     g.text(f,e.number()+"  "+f.plainSubstrByWidth(e.player(),right-20),2,y,white,true);
     g.text(f,s,right,y,accent,true);y+=11;
    }
    if(!sample&&book.carrying)g.text(f,"Carrying supply",2,81,accent,true);
    return;
   }
   long time=now();boolean pb=!sample&&book.phase==0;
   g.text(f,pb?"PERSONAL BEST":"Kuudra Splits",2,1,accent,true);
   long overall=0,pace=0;
   for(int i=0;i<7;i++){
    long ms=sample?example[i]:book.phase==i+1?time-book.step:book.splits[i];
    overall+=Math.max(ms,0);pace+=Math.max(ms,bench[i]);
    int y=14+11*i;
    g.text(f,RunBook.phases[i],2,y,ms<0?muted:white,true);
    var s=ms<0?"—":ms==0?"Skip":sec(ms);
    g.text(f,s,124-f.width(s),y,ms<=0?muted:accent,true);
   }
   g.text(f,"Overall",2,92,white,true);
   g.text(f,sec(overall),124-f.width(sec(overall)),92,accent,true);
   g.text(f,"Pace",2,103,white,true);
   g.text(f,sec(pace),124-f.width(sec(pace)),103,accent,true);
  }finally{p.popMatrix();}
 }
 static String placement(RunBook.Delivery e){
  return e.approx()?"~"+Math.round(e.ms()/1000d)+"s":sec(e.ms());
 }
 static final long[] bench={22500,12500,4400,0,3500,4600,2000};
 static final long[] example={24350,14500,4510,730,3900,4600,2310};
 static final List<RunBook.Delivery> examples=List.of(new RunBook.Delivery("Snow",1,11280,false),new RunBook.Delivery("Dawn",2,12540,false),
  new RunBook.Delivery("Ice",3,14820,false),new RunBook.Delivery("Snow",4,18290,false));
}
