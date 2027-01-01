package snowrain.ui;

import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;

// Record confirmed rewards only. Prices are frozen as soon as they become available.
public final class KuudraProfit {
 static final class Session {
  long elapsed,loot,expenses;
  Map<Long,Session> reports;
  void merge(Session event){
   loot+=event.loot;expenses+=event.expenses;paid+=event.paid;free+=event.free;unknown+=event.unknown;
   event.pending.forEach(this::add);
  }
  int paid,free,runs,unknown;
  Map<String,Long> pending=new TreeMap<>();
  void add(String id,long amount){pending.merge(id,amount,Long::sum);}
  void item(String name,int count){
   if(ARMOR.matcher(name).matches()){
    int stars=(int)name.chars().filter(c->c=='✪').count();
    int essence=108+(20*stars+5*stars*(stars+1)/2)*63/100;
    add("ESSENCE_CRIMSON",(long)essence*count);
   }else add(ProfitPrices.id(name),count);
  }
  void key(int tier){paid++;cost(tier,1);}
  void cost(int tier,int quantity){
   if(tier<1||tier>5){unknown++;return;}
   expenses+=(long)quantity*new int[]{0,160000,320000,600000,1200000,2400000}[tier];
   add("-CORRUPTED_NETHER_STAR",2L*quantity);
   add(mage?"-ENCHANTED_MYCELIUM":"-ENCHANTED_RED_SAND",(long)quantity*new int[]{0,2,4,16,40,80}[tier]);
  }
  boolean resolve(){
   return pending.entrySet().removeIf(e->{
    boolean cost=e.getKey().startsWith("-");
    double p=ProfitPrices.price(cost?e.getKey().substring(1):e.getKey());
    if(p<0)return false;
    long v=Math.round(p*e.getValue());
    if(cost)expenses+=v;else loot+=v;
    return true;
   });
  }
 }
 static final Gson JSON=new Gson();
 static final Pattern ARMOR=Pattern.compile("(Crimson|Terror|Aurora|Hollow|Fervor) (Helmet|Chestplate|Leggings|Boots)( ?✪+)?");
 static final Pattern ITEM=Pattern.compile("^([\\p{L}][\\p{L}0-9 '()✪✦!\\-]{0,80}?)(?: x([0-9,]+))?$");
 static final Pattern TIER=Pattern.compile("(?i)\\b(basic|hot|burning|fiery|infernal)\\b");
 static boolean enabled=true,background=true,mage,always;
 static Session data=new Session();
 static Path file;
 static boolean reading,paid,started,active,dirty;
 static int seenTier,claimTier,window=-1,charged,clicked;
 static long seenAt,last,until,stamp,saved,nextResolve,clickedAt;
 static final Map<String,Integer> chat=new LinkedHashMap<>();
 static final Map<String,Integer> snapshot=new LinkedHashMap<>();
 static long captured;
 static boolean snapshotPaid,claimContext;
 static int fallback;
 static final Map<String,Integer> items=new LinkedHashMap<>();
 static void settings(Menu m){
  m.group(Menu.STATS,"Profit tracker","Profit tracker","Estimate Kuudra rewards minus keys and confirmed rerolls.",enabled,()->{leave();enabled=!enabled;},()->{
   m.add(Menu.STATS,"Profit background","Show the dark card behind the figures.",background,()->background=!background);
   m.add(Menu.STATS,"Key faction","New keys use enchanted mycelium for Mage or red sand for Barbarian.",mage?"Mage":"Barbarian",()->mage=!mage);
   m.add(Menu.STATS,"Profit visibility","Always shows the card across Hypixel. Active time counts only Kuudra and rewards.",always?"Always":"Kuudra",()->always=!always);
   m.add(Menu.STATS,"Missing key tier","Only use this tier when the reward screen gives no key. Applies to future claims.",fallback==0?"Unknown":RunBook.tiers[fallback],()->fallback=(fallback+1)%6);
   if(data.unknown>0&&fallback>0)m.add(Menu.STATS,"Resolve missing keys","Apply the selected fallback to unpriced keys in this session.",data.unknown+" keys",()->{
    if(data.reports!=null)for(var report:data.reports.values())if(report.unknown>0){
     report.cost(fallback,report.unknown);report.unknown=0;report.resolve();
    }
    data.cost(fallback,data.unknown);data.unknown=0;data.resolve();persist();
   });
   m.add(Menu.STATS,"Price details","Bazaar instant sell and lowest BIN. Kuudra armor uses Crimson Essence salvage. Click for missing prices.","Details",KuudraProfit::details);
   m.add(Menu.STATS,"Reset profit","Clear this account's profit, report earnings and elapsed time.","Reset",KuudraProfit::reset);
  });
 }
 static void load(Properties p){
  enabled=Boolean.parseBoolean(p.getProperty("stats.profit","true"));
  background=Boolean.parseBoolean(p.getProperty("profit.background","true"));
  fallback=Alerts.number(p,"profit.fallback",0,0,5);
  mage=Boolean.parseBoolean(p.getProperty("profit.mage","false"));
  always=Boolean.parseBoolean(p.getProperty("profit.always","false"));
 }
 static void save(Properties p){
  p.setProperty("profit.fallback",""+fallback);
  p.setProperty("stats.profit",""+enabled);p.setProperty("profit.background",""+background);
  p.setProperty("profit.mage",""+mage);p.setProperty("profit.always",""+always);
 }
 static void details(){
  KuudraHud.notice(Minecraft.getInstance(),"Claims: "+data.paid+" paid, "+data.free+" free. Unknown keys: "+data.unknown+". Awaiting prices: "+(data.pending.isEmpty()?"none":String.join(", ",data.pending.keySet())));
 }
 static void reset(){
  var m=Minecraft.getInstance();if(!KuudraStats.server(m))return;
  KuudraStats.account(m);reading=false;items.clear();chat.clear();snapshot.clear();captured=0;data=new Session();persist();
  KuudraHud.notice(m,"Kuudra profit reset.");
 }
 static void account(Path folder){
  file=folder.resolve("profit.json");data=new Session();
  if(Files.isRegularFile(file))try{
   var loaded=JSON.fromJson(Files.readString(file),Session.class);
   if(loaded==null||loaded.pending==null)throw new IllegalArgumentException("Invalid profit file");
   data=loaded;
  }catch(Exception e){System.err.println("NIC profit load: "+e);file=null;}
 }
 static void persist(){
  if(file==null)return;
  try{
   Files.createDirectories(file.getParent());
   var tmp=file.resolveSibling("profit.tmp");Files.writeString(tmp,JSON.toJson(data));
   Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);dirty=false;saved=KuudraStats.now();
  }catch(Exception e){System.err.println("NIC profit save: "+e);saved=KuudraStats.now();}
 }
 static void leave(){
  finish();if(dirty)persist();
  snapshot.clear();captured=0;
  seenAt=until=stamp=clickedAt=0;seenTier=clicked=charged=0;window=-1;active=started=false;
 }
 static int tier(String text){
  var match=TIER.matcher(text);
  if(match.find())for(int i=1;i<=5;i++)if(match.group().equalsIgnoreCase(RunBook.tiers[i]))return i;
  return text.strip().equalsIgnoreCase("Kuudra Key")?1:0;
 }
 static String lines(net.minecraft.world.item.ItemStack stack){
  if(stack.isEmpty())return "";
  var s=new StringBuilder(KuudraTiming.clean(stack.getHoverName().getString()));
  var lore=stack.get(DataComponents.LORE);
  if(lore!=null)for(var l:lore.lines())s.append('\n').append(KuudraTiming.clean(l.getString()));
  return s.toString();
 }
 static boolean inspect(ContainerScreen c,long now){
  var menu=c.getMenu();
  if(menu.getRowCount()<4)return false;
  String title=KuudraTiming.clean(c.getTitle().getString()).toLowerCase(Locale.ROOT);
  if(!(title.contains("kuudra")||title.contains("paid chest")||title.contains("free chest")))return false;
  String button=lines(menu.getSlot(31).getItem());
  if(menu.getRowCount()>=6)button=lines(menu.getSlot(49).getItem())+"\n"+button;
  int level=tier(title);
  if(level==0)for(String line:button.split("\n"))if(line.toLowerCase(Locale.ROOT).contains("kuudra key")){
   level=tier(line);if(level==0)level=1;
  }
  if(level==0&&!title.contains("kuudra")&&!KuudraStats.here&&now>until){
   boolean evidence=false;
   for(int i=9;i<=17;i++){
    if(menu.getSlot(i).getItem().isEmpty())continue;
    String n=KuudraTiming.clean(menu.getSlot(i).getItem().getHoverName().getString());
    if(n.contains("Kuudra Teeth")||n.contains("Kraken Shard")||n.contains("Crimson Essence")){evidence=true;break;}
   }
   if(!evidence)return false;
  }
  if(window!=menu.containerId){window=menu.containerId;charged=clicked=0;seenAt=0;}
  if(level>0){seenAt=now;seenTier=level;}
  until=now+12000;
  if(clicked!=0&&menu.getRowCount()>=6&&now-clickedAt<4000){
   for(int bit=1;bit<=2;bit++)if((clicked&bit)!=0&&used(lines(menu.getSlot(49+bit).getItem()),bit))charge(bit);
  }
  return true;
 }
 static boolean used(String text,int bit){return text.toLowerCase(Locale.ROOT).contains(bit==1?"rerolled this chest":"rerolled this shard");}
 static void charge(int bit){
  if((charged&bit)!=0)return;
  charged|=bit;
  var event=new Session();event.add(bit==1?"-KISMET_FEATHER":"-WHEEL_OF_FATE",1);
  post(event);persist();
 }
 static void capture(ContainerScreen c,long now){
  snapshot.clear();captured=now;
  snapshotPaid=!KuudraTiming.clean(c.getTitle().getString()).toLowerCase(Locale.ROOT).contains("free chest");
  for(int i=9;i<=17;i++){
   var stack=c.getMenu().getSlot(i).getItem();
   if(stack.isEmpty())continue;
   String name=KuudraTiming.clean(stack.getHoverName().getString());
   var match=ITEM.matcher(name);
   if(!match.matches())continue;
   name=match.group(1);int count=stack.getCount();
   if(match.group(2)!=null)try{count=Integer.parseInt(match.group(2).replace(",",""));}catch(NumberFormatException ignored){continue;}
   if(count<=0||count>100000)continue;
   if(name.equals("Enchanted Book")){
    for(String line:lines(stack).split("\n"))if(line.matches(".+ [IVX]+")){name+=" ("+line+")";break;}
   }
   var custom=stack.get(DataComponents.CUSTOM_DATA);
   String id=custom==null?"":custom.copyTag().getStringOr("id","");
   if(id.equals("ESSENCE_CRIMSON"))name="Crimson Essence";
   if(id.isEmpty()&&!name.equals("Crimson Essence")&&ProfitPrices.price(ProfitPrices.id(name))<0)continue;
   if(name.contains("Glass Pane")||name.equals("Enchanted Book"))continue;
   snapshot.merge(name,count,Integer::sum);
  }
 }
 public static void click(int id,int slot){
  if(!enabled||(slot!=31&&slot!=50&&slot!=51))return;
  var m=Minecraft.getInstance();long now=KuudraStats.now();
  if(!KuudraStats.server(m)||!(m.gui.screen() instanceof ContainerScreen c)||c.getMenu().containerId!=id||slot>=c.getMenu().getRowCount()*9)return;
  KuudraStats.account(m);
  if(!inspect(c,now))return;
  if(slot==31){
   if(lines(c.getMenu().getSlot(31).getItem()).contains("Click to open!"))capture(c,now);
   return;
  }
  String label=lines(c.getMenu().getSlot(slot).getItem());
  int bit=slot-49;
  if(!used(label,bit)&&label.toLowerCase(Locale.ROOT).contains("reroll")){clicked|=bit;clickedAt=now;}
 }
 static void message(String line,long now){
  if(!enabled)return;
  if(RunBook.ENTER.matcher(line).find()&&!line.contains(" > ")||KuudraTiming.phaseOf(line)==1)started=true;
  if(started&&(line.equals("KUUDRA DOWN!")||line.equals("DEFEAT"))){
   started=false;until=now+30000;
   if(line.equals("KUUDRA DOWN!")){data.runs++;persist();}
  }
  if(line.equals("PAID CHEST REWARDS")||line.equals("FREE CHEST REWARDS")){
   finish();paid=line.startsWith("PAID");reading=true;last=now;
   claimTier=seenAt!=0&&now-seenAt<12000?seenTier:KuudraStats.here?KuudraStats.book.tier:0;
   claimContext=KuudraStats.here||now<until;
   if(captured!=0&&now-captured<5000&&paid==snapshotPaid){
    items.putAll(snapshot);claimContext=true;
   }
   snapshot.clear();captured=0;
   seenAt=0;return;
  }
  if(!reading)return;
  var match=ITEM.matcher(line);
  if(now-last>1500||!match.matches()||chat.size()>=30){finish();return;}
  try{
   int count=match.group(2)==null?1:Integer.parseInt(match.group(2).replace(",",""));
   if(count>0&&count<=100000)chat.merge(match.group(1),count,Integer::sum);
  }catch(NumberFormatException ignored){}
  last=now;
 }
 // Associate claims with the session in which they were collected, never a guessed drop run.
 static void post(Session event){
  event.resolve();data.merge(event);
  var runs=KuudraStats.book.runs;
  if(runs.isEmpty())return;
  var latest=runs.getLast();
  long age=System.currentTimeMillis()-latest.date();
  if(age<0||age>=RunInsights.BREAK)return;
  if(data.reports==null)data.reports=new HashMap<>();
  data.reports.computeIfAbsent(latest.date(),k->new Session()).merge(event);
 }
 static void finish(){
  if(!reading)return;
  reading=false;
  chat.forEach((name,n)->items.merge(name,n,Math::max));chat.clear();
  if((!items.isEmpty()||!paid)&&(items.containsKey("Kuudra Teeth")||items.containsKey("Kraken Shard")||claimContext)){
   var event=new Session();items.forEach(event::item);
   if(paid)event.key(claimTier==0?fallback:claimTier);else event.free++;
   post(event);until=last+30000;persist();
  }
  items.clear();
 }
 static void tick(Minecraft m,long now){
  if(!enabled)return;
  if(reading&&now-last>1500)finish();
  if(m.gui.screen() instanceof ContainerScreen c)inspect(c,now);else window=-1;
  active=KuudraStats.here||now<until;
  if(active&&stamp!=0){data.elapsed+=Math.clamp(now-stamp,0L,1000L);dirty=true;}
  stamp=now;
  if(dirty&&now-saved>15000)persist();
  if(now>=nextResolve&&(active||!data.pending.isEmpty())){
   nextResolve=now+1000;ProfitPrices.refresh();
   if(data.resolve()){
    if(data.reports!=null)for(var report:data.reports.values())report.resolve();
    persist();
   }
  }
 }

 static String coins(double n){
  return String.format(Locale.ROOT,"%.2f%s",n>=1e9?n/1e9:n>=1e6?n/1e6:n>=1e3?n/1e3:n,n>=1e9?"B":n>=1e6?"M":n>=1e3?"K":"");
 }
 static void draw(Minecraft m,GuiGraphicsExtractor g,boolean preview){
  if(!preview&&(!enabled||!KuudraStats.server(m)||m.gui.screen()!=null||!active&&!always))return;
  var b=RavenWidget.PROFIT.preview(g.guiWidth(),g.guiHeight());
  var pose=g.pose();pose.pushMatrix();
  try{
   pose.translate((float)b.x(),(float)b.y());pose.scale(b.scale(),b.scale());
   card(m,g,preview);
  }finally{pose.popMatrix();}
 }
 static void card(Minecraft m,GuiGraphicsExtractor g,boolean sample){
  long loot=sample?48600000:data.loot,cost=sample?30000000:data.expenses,elapsed=sample?1800000:data.elapsed;
  int runs=sample?12:data.runs,claims=data.free+data.paid;
  long total=loot-cost;
  boolean pending=!sample&&(!data.pending.isEmpty()||data.unknown>0);
  var f=m.font;int white=0xfff1f3ff,muted=0xffc1c8df,red=0xffff9697;
  if(background){
   g.fill(0,3,200,70,0xe90d101c);g.fill(1,1,199,3,0xe90d101c);g.fill(1,70,199,72,0xe90d101c);
   g.fill(3,0,197,1,0xe90d101c);g.fill(3,72,197,73,0xe90d101c);
  }
  g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,KuudraHud.LOGO,8,5,0,0,14,14,14,14);
  g.text(f,"Kuudra profit",26,9,Styles.current().accent(),true);
  String time=(runs==0&&claims>0?claims+" claims":runs+" runs")+" / "+elapsed/60000+"m";
  var p=g.pose();p.pushMatrix();p.translate(190,9);
  float shrink=Math.min(1f,81f/Math.max(1,f.width(time)));p.scale(shrink,shrink);
  g.text(f,time,-f.width(time),0,muted,true);p.popMatrix();
  String amount=pending?"Pending":(total>=0?"+":"-")+coins(Math.abs(total));
  p.pushMatrix();p.translate(10,27);
  float zoom=Math.min(1.6f,91f/Math.max(1,f.width(amount)));p.scale(zoom,zoom);
  g.text(f,amount,0,0,pending?0xffffcf73:total>=0?0xff68edbb:red,true);p.popMatrix();
  String rate=pending?(data.unknown>0?"Key tier missing":"Pricing loot"):elapsed<60000?"--/h":(total<0?"-":"")+coins(Math.abs(total)*3600000d/elapsed)+"/h";
  g.text(f,rate,190-f.width(rate),31,white,true);
  g.fill(10,49,190,50,0x776a7699);
  String out="-"+coins(cost),left=coins(loot);
  p.pushMatrix();p.translate(10,57);
  float small=Math.min(.86f,180f/(42+f.width(left)+f.width("Keys + rerolls")+f.width(out)));
  p.scale(small,small);
  int right=Math.round(180/small);
  g.text(f,"Loot",0,0,muted,true);g.text(f,left,28,0,white,true);
  g.text(f,"Keys + rerolls",right-f.width(out)-f.width("Keys + rerolls")-6,0,muted,true);
  g.text(f,out,right-f.width(out),0,red,true);p.popMatrix();
 }
}
