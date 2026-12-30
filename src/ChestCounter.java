package snowrain.ui;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.*;

// Kuudra reward counter, adapted from IQ 1.0.8. See LICENSE_IQ.txt.
final class ChestCounter {
 static boolean enabled=true,always,party,smart=true;
 private static final Pattern PAGE=Pattern.compile("^(?:\\((\\d{1,2})/(\\d{1,2})\\)\\s*)?(croesus|vesuvius)$",Pattern.CASE_INSENSITIVE);
 private static final Pattern CHEST=Pattern.compile("(?i)^kuudra - (basic|hot|burning|fiery|infernal)$");
 private static final String[] colors={"§f","§2","§a","§e","§6","§c","§4§l"};
 private static Path file;
 private static int count,stable,lastPage,lastId=-1,lastCount=-1;
 private static boolean running,area;
 private static long lastRun,lastClaim,menuUntil;
 private static String vendor="";
 private static int[] pages=new int[0];
 private static long expires;
 static void settings(Menu m){
  m.group(Menu.STATS,"Chest counter","Chest counter","Track unclaimed Kuudra rewards up to 60.",enabled,()->enabled=!enabled,()->{
   m.add(Menu.STATS,"Counter visibility","Always hides after five minutes without a run.",always?"Always":"Kuudra areas",()->always=!always);
   m.add(Menu.STATS,"Smart tracking","Visit every Croesus or Vesuvius page to sync unclaimed Kuudra chests.",smart,()->{smart=!smart;invalidate();});
   m.add(Menu.STATS,"Chest party announcements","Send party chat reminders at 10-run milestones, 59 and 60.",party,()->party=!party);
   m.add(Menu.STATS,"Reset chest counter","Clear NIC's count for this account. Does not open chests.","Reset",ChestCounter::reset);
  });
 }
 static void load(Properties p){
  enabled=Boolean.parseBoolean(p.getProperty("chests.enabled","true"));
  smart=Boolean.parseBoolean(p.getProperty("chests.smart","true"));
  always=Boolean.parseBoolean(p.getProperty("chests.always","false"));
  party=Boolean.parseBoolean(p.getProperty("chests.party","false"));
 }
 static void save(Properties p){
  p.setProperty("chests.enabled",""+enabled);p.setProperty("chests.smart",""+smart);
  p.setProperty("chests.always",""+always);p.setProperty("chests.party",""+party);
 }
 static void leave(){
  running=area=false;lastRun=lastClaim=menuUntil=0;invalidate();
 }
 static void account(Path folder){
  file=folder.resolve("chests.txt");count=0;
  try{if(Files.isRegularFile(file))count=Math.clamp(Integer.parseInt(Files.readString(file).strip()),0,60);}
  catch(IOException|NumberFormatException e){System.err.println("NIC chest count: "+e);}
 }
 private static void invalidate(){
  pages=new int[0];stable=0;lastId=-1;expires=0;
 }
 private static void set(int n){
  count=Math.clamp(n,0,60);
  if(file==null)return;
  try{
   Files.createDirectories(file.getParent());
   Path tmp=file.resolveSibling("chests.tmp");
   Files.writeString(tmp,""+count);
   Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);
  }catch(IOException e){System.err.println("NIC chest count: "+e);}
 }
 static int reset(){
  var m=Minecraft.getInstance();
  if(!KuudraStats.server(m))return 0;
  KuudraStats.account(m);
  invalidate();set(0);KuudraHud.notice(m,"Chest counter reset to 0/60.");return 1;
 }
 static String text(int n){return colors[n/10]+n+"§7/60";}
 static void message(Minecraft m,String line,long now){
  if(line.startsWith("Sending you to ")||line.equals("[NPC] Elle: Talk with me to begin!"))running=false;
  if(RunBook.ENTER.matcher(line).find()&&!line.contains(" > ")||KuudraTiming.phaseOf(line)==1)running=true;
  if(running&&(line.equals("KUUDRA DOWN!")||line.equals("DEFEAT"))){
   running=false;lastRun=now;invalidate();
   if(count>=60)return;
   set(count+1);
   if(!enabled)return;
   String call=null;
   if(count==60){
    m.gui.hud.setSubtitle(Component.literal("§aChest limit reached"));
    m.gui.hud.setTitle(Component.literal("§b§l60/60"));
    KuudraHud.notice(m,"Your chest tracker is full! Run /nic resetchests to reset it.");
    call="Run 60/60, opening chests :)";
   }else if(count==59)call="Run 59/60, don't forget to !dt next run.";
   else if(count%10==0)call="Completed "+count+" runs, "+(60-count)+" left to reach my chest limit.";
   if(party&&call!=null&&m.getConnection()!=null)m.getConnection().sendCommand("pc [NIC] "+call);
  }
  if((line.equals("PAID CHEST REWARDS")||line.equals("FREE CHEST REWARDS"))&&now-lastClaim>300
     &&(area||KuudraStats.here||now<menuUntil||lastRun>0&&now-lastRun<30000)){
   lastClaim=now;invalidate();
   if(count>0){set(count-1);if(enabled)KuudraHud.notice(m,"Chest tracker updated: "+(count+1)+" → "+text(count));}
  }
 }
 static int page(String title,int id,int amount,long now){
  var hit=PAGE.matcher(title);
  if(!hit.matches()){stable=0;lastId=-1;return -1;}
  int page=hit.group(1)==null?1:Integer.parseInt(hit.group(1));
  int size=hit.group(2)==null?1:Integer.parseInt(hit.group(2));
  if(page<1||page>size||amount<0||amount>28)return -1;
  if(size!=pages.length||!vendor.equalsIgnoreCase(hit.group(3))||now>=expires){
   pages=new int[size];Arrays.fill(pages,-1);vendor=hit.group(3);stable=0;
  }
  expires=now+120000;
  if(lastId!=id||lastPage!=page||lastCount!=amount)stable=0;
  lastId=id;lastPage=page;lastCount=amount;
  if(++stable!=4)return -1;
  pages[page-1]=amount;
  int sum=0;
  for(int n:pages){if(n<0)return -1;sum+=n;}
  return Math.min(60,sum);
 }
 static void tick(Minecraft m,long now){
  if(m.player.tickCount%10==0){
   area=false;
   var board=m.level.getScoreboard();var obj=board.getDisplayObjective(DisplaySlot.SIDEBAR);
   if(obj!=null)for(var e:board.listPlayerScores(obj)){
    if(e.isHidden())continue;
    String line=KuudraTiming.clean(PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()),e.ownerName()).getString()+" "+(e.display()==null?"":e.display().getString()));
    if(line.contains("Dungeon Hub")||line.contains("Forgotten Skull")||line.contains("Kuudra's Hollow")){area=true;break;}
   }
  }
  if(!(m.gui.screen() instanceof ContainerScreen c)){stable=0;lastId=-1;return;}
  String title=KuudraTiming.clean(c.getTitle().getString());
  if(CHEST.matcher(title).matches())menuUntil=now+10000;
  if(!smart||!PAGE.matcher(title).matches()){stable=0;lastId=-1;return;}
  var menu=c.getMenu();
  int slots=menu.getRowCount()*9,n=0;boolean loaded=false;
  for(int i=0;i<slots;i++){
   var stack=menu.getSlot(i).getItem();if(stack.isEmpty())continue;
   loaded=true;
   if(i<10||i>43||i%9==0||i%9==8||!KuudraTiming.clean(stack.getHoverName().getString()).toLowerCase(Locale.ROOT).contains("kuudra's hollow"))continue;
   var lore=stack.get(DataComponents.LORE);
   if(lore!=null&&lore.lines().stream().anyMatch(l->KuudraTiming.clean(l.getString()).contains("Chests expire in")))n++;
  }
  if(!loaded){stable=0;return;}
  int total=page(title,menu.containerId,n,now);
  if(total>=0&&count!=total){
   int old=count;set(total);
   if(enabled)KuudraHud.notice(m,"Chest tracker updated: "+old+" → "+text(total));
  }
 }
 static void draw(Minecraft m,GuiGraphicsExtractor g,boolean preview){
  if(!preview&&(!enabled||count==0||!KuudraStats.server(m)||m.gui.screen()!=null||
    !(always?lastRun>0&&KuudraStats.now()-lastRun<300000:area||KuudraStats.here)))return;
  var b=RavenWidget.CHESTS.preview(g.guiWidth(),g.guiHeight());
  var pose=g.pose();pose.pushMatrix();
  try{
   pose.translate((float)b.x(),(float)b.y());pose.scale(b.scale(),b.scale());
   g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,KuudraHud.LOGO,0,0,0,0,10,10,10,10);
   g.text(m.font,text(preview?20:count),13,1,0xffffffff,true);
  }finally{pose.popMatrix();}
 }
}
