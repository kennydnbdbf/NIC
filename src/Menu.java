package snowrain.ui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import com.kast1ent.kastsize.*;
import com.kast1ent.kastsize.client.KastSizeClient;
import dev.targethealth.client.Extras;
import java.util.*;
import nic.kuudra.Tracker;
import static snowrain.ui.Prefs.*;

public final class Menu extends Screen {
 private static final String MOD_VERSION=net.fabricmc.loader.api.FabricLoader.getInstance()
  .getModContainer("snowrainplus").map(mod->mod.getMetadata().getVersion().getFriendlyString().split("[+]",2)[0])
  .orElse("Dev");
 record Section(String name,Runnable children){}
 record Row(int tab,String title,String hint,String value,Runnable run,Section header,boolean child,String location){
  String displayName(){return header==null?title:header.name;}
 }
 record Spot(String title,double x,double y,double w,double h){}
 static final int FINDER=22,SIDE=216,PIC=480,TOP=76;

 static final int[] order={0,6,21,2,20,3,7,1,8,5,4};
 static final int GENERAL=6,P1=24,P2=25,P3=26,P4=27,STATS=28;
 static final int[] raven={0,9,10,11,15,16,17,18,19,FINDER,23},kuudraTabs={GENERAL,P1,P2,P3,P4,STATS};
 static final String[] ravenNames={"ESP","Chests","Loot","Alerts","Roster","Combat","Map","Bars","Killswitch","Finder","Salvage"};
 static final int[] headings={0,3,8};
 static final String[] headingNames={"GAME MODES","DISPLAY","INPUT"};
 int ravenPage,kuudraPage=6;
 boolean previewOpen;
 boolean previewAllowed(){return Extras.previews&&!flat()&&tab!=FINDER&&tab!=3&&tab!=5&&tab!=P1;}
 boolean previewing(){return previewOpen&&previewAllowed();}
 int[] pages(){return in(raven,tab)?raven:in(kuudraTabs,tab)?kuudraTabs:null;}
 static boolean in(int[] pages,int page){for(int i:pages)if(i==page)return true;return false;}
 static String sideName(int id){return id==0?"Ravengard":id==6?"Kuudra":category(id);}
 static int section(int id){return in(raven,id)?0:in(kuudraTabs,id)?6:id;}
 static final Set<String> INFO=Set.of("Runs","Runs restarted","Runs failed","Wand cooldown","Weapon speed","Shield status","Chest filter");
 final Set<String> expanded=new HashSet<>();
 boolean inSection;
 int childPage=-1;
 List<Row> rows=new ArrayList<>();
 int tab;
 double scroll;
 boolean ratioDrag;
 final double[] positions=new double[29];
 int page(){return tab;}
 static String category(int id){
  return switch(id){
   case 0->"ESP";case 1->"KastSize";case 2->"HUD";case 3->"Style";case 4->"Keys";case STATS->"Statistics";case GENERAL->"General";case P1->"P1 · Supplies";case P2->"P2 · Build";case P3->"P3 · Stun";case P4->"P4 · Rend";case 5->"Commands";case 7->"Camera";case 8->"Chat";case 9->"Chests";case 10->"Loot";
   case 11->"Alerts";case 15->"Player list";case 16->"Combat";case 17->"Map";case 18->"Health bars";case 19->"Killswitch";case 20->"Graphics";case 21->"Snowtris";
   case FINDER->"Material finder";case 23->"Salvage";default->"";
  };
 }
 void navigate(int destination){
  if(!flat())positions[tab]=scroll;
  if(in(raven,destination))ravenPage=destination;
  if(in(kuudraTabs,destination))kuudraPage=destination;
  scrollDragging=ratioDrag=false;sliding=null;
  tab=destination;
  if(search!=null)search.setValue("");
  query="";scroll=positions[tab];dirty=true;
  if(tab==FINDER)Finder.open();
 }
 void reveal(Row result){
  String prefix=category(result.tab)+" / ";
  if(result.location.startsWith(prefix))expanded.add(result.location.substring(prefix.length()));
  navigate(result.tab);collect();
  double y=0;
  for(Row r:rows){
   if(r.title.equals(result.title)&&(!r.child||r.location.equals(result.location))){scroll=y-60;break;}
   y+=height(r);
  }
  flash=result.title;flashUntil=System.nanoTime()+1_200_000_000L;clampScroll();
 }
 /** Opens the setting a part of the preview stands for. */
 void jump(String title){
  String before=query;query=title;dirty=true;collect();
  Row found=null;
  for(Row r:rows)if(r.title.equals(title)||found==null&&r.location.endsWith(" / "+title))found=r;
  query=before;dirty=true;
  if(found!=null)reveal(found);
 }
 String flash="";
 long flashUntil;
 boolean searching,scrollDragging;
 double grab;
 String groupName="";
 boolean flat(){return !query.isEmpty();}
 String query="";
 double mx,my,scale=1;
 int left,top;
 final Hd view=new Hd(),picture=new Hd();
 final List<Spot> spots=new ArrayList<>();
 boolean paint=true;
 int hovered;
 public Menu(){
  super(Component.literal("NECRONISCOOL"));
  ravenPage=savedTab("raven",raven,0);
  kuudraPage=savedTab("kuudra",kuudraTabs,GENERAL);
  int category=savedTab("category",order,0);
  tab=category==0?ravenPage:category==GENERAL?kuudraPage:category;
  previewOpen=Boolean.parseBoolean(menuState.getProperty("menu.view.preview"));
  for(String name:menuState.getProperty("menu.view.sections","").split("\n"))
   if(!name.isBlank())expanded.add(name);
  for(int i=0;i<positions.length;i++){
   try{
    double pos=Double.parseDouble(menuState.getProperty("menu.view.scroll."+i,"0"));
    if(Double.isFinite(pos)&&pos>0)positions[i]=pos;
   }catch(NumberFormatException ignored){}
  }
  scroll=positions[tab];
 }
 private static int savedTab(String key,int[] pages,int fallback){
  try{
   int id=Integer.parseInt(menuState.getProperty("menu.view."+key,"-1"));
   if(in(pages,id))return id;
  }catch(NumberFormatException ignored){}
  return fallback;
 }
 private void rememberView(){
  if(!flat())positions[tab]=scroll;
  menuState.clear();
  menuState.setProperty("menu.view.category",""+section(tab));
  menuState.setProperty("menu.view.raven",""+ravenPage);
  menuState.setProperty("menu.view.kuudra",""+kuudraPage);
  menuState.setProperty("menu.view.preview",""+previewOpen);
  menuState.setProperty("menu.view.sections",String.join("\n",new TreeSet<>(expanded)));
  for(int i=0;i<positions.length;i++)if(positions[i]>0)menuState.setProperty("menu.view.scroll."+i,""+positions[i]);
 }
 public boolean isPauseScreen(){return false;}
 void add(int i,String t,String h,Object v,Runnable r){
  if(childPage>=0)i=childPage;
  if(!flat()&&page()!=i)return;
  String category=category(i);
  String path=groupName.isEmpty()?category:category+" / "+groupName;
  if(!flat()||matches((section(i)==0?"Ravengard ":section(i)==6?"Kuudra ":"")+path+" "+t+" "+h+" "+v))
   rows.add(new Row(i,t,h,String.valueOf(v),r,null,inSection,path));
 }
 void group(int page,String name,String label,String hint,Boolean value,Runnable toggle,Runnable children){
  // HP9 supplies these sections with their original page IDs, including child rows.
  if(name.equals("Miniboss markers"))page=17;
  if(name.equals("Auto clicker"))page=16;
  int destination=page;
  Runnable content=children;
  children=()->{int previous=childPage;childPage=destination;try{content.run();}finally{childPage=previous;}};
  // Search also visits children of collapsed sections.
  if(flat()){
   groupName=name;
   try{
    if(toggle!=null)add(page,label,hint,value,toggle);
    children.run();
   }finally{groupName="";}
   return;
  }
  if(page()!=page)return;
  Section header=new Section(name,children);
  rows.add(new Row(page,label,hint,value==null?"":value.toString(),toggle,header,false,""));
  if(expanded.contains(name)){
   inSection=true;groupName=name;
   try{header.children.run();}finally{inSection=false;groupName="";}
  }
 }
 boolean pageExpanded(){
  for(Row r:rows)if(r.header!=null&&!expanded.contains(r.header.name))return false;
  return true;
 }
 void expandPage(){
  boolean close=pageExpanded();
  for(Row r:rows)if(r.header!=null){
   if(close)expanded.remove(r.header.name);else expanded.add(r.header.name);
  }
  scroll=0;dirty=true;
 }
 static final int COMMAND_BASE=200; // NicExtras owns key IDs 101 through 103.
 int listening,editing=-1;
 boolean dirty=true;
 static final String[] themes=Styles.names;
 EditBox search,editor;
 protected void init(){
  if(tab==FINDER)Finder.open();
  dirty=true;searching=false;editing=-1;
  // Only for typing: the menu draws their text itself
  editor=new EditBox(font,0,0,400,12,Component.literal("Edit text"));
  search=new EditBox(font,0,0,400,12,Component.literal("Search settings"));
  search.setMaxLength(64);search.setValue(query);
  search.setResponder(v->{
   if(query.isEmpty()&&!v.isBlank())positions[tab]=scroll;
   query=v.strip();scroll=query.isEmpty()?positions[tab]:0;dirty=true;
  });
 }
 boolean matches(String text){
  String hay=text.toLowerCase(Locale.ROOT);
  for(String word:query.toLowerCase(Locale.ROOT).replace("ravenguard","ravengard").split("\\s+"))
   if(!hay.contains(word))return false;
  return true;
 }
 static final int SWING=5,RAT_SIZE=6;
 private int ratTenths(){
  String value=editor.getValue().strip().replace(',', '.');
  if(!value.matches("(?:[01](?:[.][0-9])?|[.][0-9]|2(?:[.]0)?)"))return -1;
  return new java.math.BigDecimal(value).movePointRight(1).intValueExact();
 }
 private boolean validWindow(){
  String value=editor.getValue();
  return value.matches("[0-9]{3,4}")&&Integer.parseInt(value)>=100&&Integer.parseInt(value)<=1000;
 }
 static final int NUMBER=7;
 String numeric="";
 int units(String name){
  return switch(name){
   case "Left CPS","Right CPS","Terminator CPS"->2;case "Crate reach","ARR","DAS","DCD"->10;
   case "Horizontal speed"->20;
   case "Vertical speed"->40;
   case "Aspect slider"->100;
   default->1;
  };
 }
 String displayNumber(String name,int raw){
  return java.math.BigDecimal.valueOf(raw).divide(java.math.BigDecimal.valueOf(units(name))).stripTrailingZeros().toPlainString();
 }
 void number(String name){
  numeric=name;
  edit(NUMBER);
 }
 int parsedNumber(){
  String v=editor.getValue().strip().replace(',','.');
  if(!v.matches("-?(?:[0-9]+(?:[.][0-9]+)?|[.][0-9]+)"))return Integer.MIN_VALUE;
  try{
   int n=new java.math.BigDecimal(v).multiply(java.math.BigDecimal.valueOf(units(numeric))).intValueExact();
   if(n>=min(numeric)&&n<=max(numeric))return n;
  }catch(ArithmeticException ignored){}
  return Integer.MIN_VALUE;
 }
 String numberHelp(){
  if(parsedNumber()!=Integer.MIN_VALUE)return "Enter saves";
  return displayNumber(numeric,min(numeric))+"-"+displayNumber(numeric,max(numeric));
 }
 void edit(int id){
  editing=id;searching=false;listening=0;
  editor.setMaxLength(id==SWING||id==RAT_SIZE?32:id==4?32:id==3?64:256);
  editor.setValue(id==NUMBER?displayNumber(numeric,current(numeric)):id==RAT_SIZE?String.valueOf(KuudraHud.expansion/10d):id==SWING?Integer.toString(KuudraHud.window):id==4?Pickup.title:id==3?Alerts.title:ChatKeys.messages[id-COMMAND_BASE]);
  setFocused(editor);editor.setFocused(true);
  editor.moveCursorToEnd(false);editor.setHighlightPos(0);
 }
 void cancelEdit(){
  if(editing<0)return;
  editing=-1;editor.setFocused(false);setFocused(null);dirty=true;
 }
 void commit(){
  String value=editor.getValue();
  if(editing==NUMBER){
   int n=parsedNumber();if(n==Integer.MIN_VALUE)return;
   updateSlider(numeric,n);
   if(numeric.equals("Aspect slider"))KastSize.saveConfig();
   if(Roster.dirty)Roster.save();
  }
  else if(editing==RAT_SIZE){int n=ratTenths();if(n<0)return;KuudraHud.expansion=n;}
  else if(editing==SWING){if(!validWindow())return;KuudraHud.window=Integer.parseInt(value);}
  else if(editing==4)Pickup.title=value.isBlank()?Pickup.DEFAULT:value;
  else if(editing==3)Alerts.title=value.isBlank()?Alerts.DEFAULT:value.strip();
  else{
   if(!value.isBlank()&&!ChatKeys.validText(value))return;
   ChatKeys.messages[editing-COMMAND_BASE]=value.strip();
   if(value.isBlank())ChatKeys.keys[editing-COMMAND_BASE]=0;
  }
  cancelEdit();Prefs.save();
 }
 boolean editingRow(Row r){
  if(editing<0)return false;
  return r.title.equals(editing==NUMBER?numeric:editing==RAT_SIZE?"Rat expansion":editing==SWING?"Rend swing window":editing==4?"Pickup text":editing==3?"Alert title":"Command or message "+(editing-COMMAND_BASE+1));
 }
 boolean duplicate(int k){if(listening>=COMMAND_BASE&&(k==Extras.killKey||k==Extras.clickerKey||k==Extras.mapKey))return true;if((listening!=10&&k==Scout.key)||(listening!=11&&k==HeldClicks.key(11))||(listening!=12&&k==HeldClicks.key(12)))return true;for(int i=0;i<ChatKeys.count;i++)if(listening!=COMMAND_BASE+i&&ChatKeys.keys[i]==k)return true;return false;}
 String notice="";
 void bind(int id,String name,String hint,int code){
  String key=id==3?KastSizeClient.menuKey().getTranslatedKeyMessage().getString():code==0?"Unbound":InputConstants.Type.KEYBOARD.getOrCreate(code).getDisplayName().getString();
  add(id>=COMMAND_BASE?5:id>=11?GENERAL:id==10?7:id>=8?15:id==2?0:id==7?7:4,name,listening==id?(notice.isEmpty()?"Esc cancels. Backspace clears.":notice):hint,listening==id?"Press a key":key,()->{listening=id;notice="";});
 }
 long confirmReset;
 int updates,blink;
 @Override public void tick(){
  super.tick();
  if(!flash.isEmpty()||((searching||editing>=0)&&++blink%10==0))paint=true;
  if(System.nanoTime()>flashUntil)flash="";
  if((tab==11||tab==6||tab==16||flat())&&++updates%10==0)dirty=true;
 }
 void kuudra(){
  if(Cosmetics.hasAddon())add(GENERAL,"Kuudra jump scare","A 1% chance after defeating Kuudra.",kuudraScare,()->kuudraScare=!kuudraScare);
  if(Cosmetics.hasAddon())add(GENERAL,"SkyBlock and Ravengard loading screens","Show artwork and random tips during warps and for one second after arrival.",warpArt,()->warpArt=!warpArt);
  group(GENERAL,"Death Tracker","Death Tracker","Session totals and party death counts",null,null,()->{
   add(6,"Runs","Kuudra runs started this session",Tracker.runs(),()->{});
   add(6,"Runs restarted","New attempt after an unfinished run",Tracker.restarts(),()->{});
   add(6,"Runs failed","Runs ending in DEFEAT",Tracker.failures(),()->{});
   add(6,"Party !deathcount","Reply to !deathcount in Hypixel party chat",Tracker.party,()->Tracker.party=!Tracker.party);
   add(6,"Reset session","Clear run and death totals",confirmReset>System.nanoTime()?"Confirm reset":"Reset",()->{
    long now=System.nanoTime();if(confirmReset>now){Tracker.reset();confirmReset=0;}else confirmReset=now+3000000000L;
   });
  });
  group(GENERAL,"Waypoints","Waypoints","Highlight saved blocks in Kuudra",nic.kuudra.Waypoints.enabled(),nic.kuudra.Waypoints::toggle,()->{
   add(GENERAL,"Manage waypoints","Add, edit, delete or preview  /  "+nic.kuudra.Waypoints.size()+" saved","Open",()->nic.kuudra.Waypoints.manage(this));
  });
  group(GENERAL,"Auto GFS pearls","Auto GFS pearls","Refill ender pearls from sacks up to 16.",pearls,()->pearls=!pearls,()->{
   add(GENERAL,"Refill mode","Get only the missing pearls from sacks, up to 16 total.",pearlTimer?"Timer":"Threshold",()->pearlTimer=!pearlTimer);
   add(GENERAL,"Pearl threshold","Threshold mode: refill at or below this count.",pearlThreshold,()->{});
   add(GENERAL,"Refill delay","Timer mode: seconds below 16 before refilling.",pearlDelay+" s",()->{});
  });
  if(tab==GENERAL||flat())HeldClicks.settings(this);
  KuudraActions.settings(this);
  KuudraHud.settings(this);
  RunHistory.settings(this);
  group(P3,"Auto GFS poisons","Auto GFS poisons","Refill arrow poison when Elle announces the Ballista is ready.",poisonGfs,()->poisonGfs=!poisonGfs,()->{
   add(P3,"Arrow poison","Choose one poison to refill from sacks.",twilight?"Twilight":"Toxic",()->twilight=!twilight);
   add(P3,"Poison target","Total to carry, including poison already in your inventory.",poisonTarget,()->{});
   add(P3,"T5 only","Only refill in Infernal Kuudra.",poisonT5,()->poisonT5=!poisonT5);
  });
 }
 void color(int page,Palette target){
  add(page,target.label+" color","Open color wheel or enter a hex code",target.hex(),()->target.open(this));
 }
 String sliding;
 boolean slider(String name){
  if(KuudraActions.min(name)>=0)return true;
  return switch(name){
   case "Horizontal speed","Vertical speed","Terminator CPS","Left CPS","Right CPS","Poison target","Pearl threshold","Refill delay","Heal below","Block duration","Clicks per second","First click delay","Random delay","Roster scale","Panel opacity","Row limit","Refresh interval","Minimum crowns","Health threshold","Pickup volume","Snowtris volume","ARR","DAS","DCD","SDF"->true;
   default->false;
  };
 }
 int min(String name){if(name.equals("Aspect slider"))return 100;if(name.equals("Magnification"))return 2;if(KuudraActions.min(name)>=0)return KuudraActions.min(name);return switch(name){case "Terminator CPS","Left CPS","Right CPS"->6;case "Poison target","Refill delay","SDF"->1;case "Block duration"->50;case "Heal below","Health threshold"->1;case "Clicks per second"->1;case "First click delay"->0;case "Random delay"->0;case "Roster scale"->25;case "Panel opacity"->0;case "Row limit"->1;case "Refresh interval"->2;default->0;};}
 int max(String name){if(name.equals("Aspect slider"))return 300;if(name.equals("Magnification"))return 16;
  if(KuudraActions.min(name)>=0)return KuudraActions.max(name);
  return switch(name){case "Horizontal speed","Vertical speed"->20;case "Terminator CPS"->50;case "Left CPS","Right CPS"->44;case "Poison target"->64;case "Pearl threshold"->15;case "Refill delay"->60;case "ARR"->50;case "DAS"->300;case "DCD"->200;case "SDF"->41;case "Block duration"->2000;case "Heal below"->100;case "Clicks per second"->20;case "First click delay"->500;case "Random delay"->500;case "Roster scale"->400;case "Panel opacity"->100;case "Row limit"->21;case "Refresh interval"->20;case "Minimum crowns","Pickup volume","Snowtris volume"->100;case "Health threshold"->Alerts.maximum();default->128;};
 }
 int current(String name){if(name.equals("Aspect slider"))return Math.round(KastSize.getConfig().customAspect*100);if(name.equals("Magnification"))return Zoom.base;
  if(KuudraActions.min(name)>=0)return KuudraActions.current(name);
  return switch(name){
   case "Horizontal speed"->Scout.horizontal;
   case "Vertical speed"->Scout.vertical;
   case "Terminator CPS"->HeldClicks.termRate;
   case "Left CPS","Right CPS"->HeldClicks.rate(name);
   case "Poison target"->poisonTarget;
   case "Pearl threshold"->pearlThreshold;
   case "Refill delay"->pearlDelay;
   case "Heal below"->Combat.threshold;
   case "Block duration"->Combat.duration;
   case "Clicks per second"->Loot.cps;
   case "First click delay"->Loot.firstDelay;
   case "Random delay"->Loot.randomDelay;
   case "Roster scale"->Math.round(Roster.cfg.scale*100);
   case "Panel opacity"->Roster.cfg.backgroundOpacity;
   case "Row limit"->Roster.cfg.maxRows;
   case "Refresh interval"->Roster.cfg.refreshTicks;
   case "Minimum crowns"->Loot.minimum;
   case "ARR"->Handling.arr;
   case "DAS"->Handling.das;
   case "DCD"->Handling.dcd;
   case "SDF"->Handling.sdf;
   case "Snowtris volume"->fluxVolume;
   case "Pickup volume"->Pickup.volume;
   default->Math.min(Alerts.hp,Alerts.maximum());
  };
 }
 void updateSlider(String name,int value){
  if(KuudraActions.update(name,Math.clamp(value,min(name),max(name)))){dirty=true;return;}
  if(Set.of("Roster scale","Panel opacity","Row limit","Refresh interval").contains(name))Roster.dirty=true;
  int n=Math.clamp(value,min(name),max(name));
  switch(name){
   case "Aspect slider"->{var k=KastSize.getConfig();k.useCustomAspect=true;k.customAspect=n/100f;}
   case "Magnification"->Zoom.base=n;
   case "Horizontal speed"->Scout.horizontal=n;
   case "Vertical speed"->Scout.vertical=n;
   case "Terminator CPS"->HeldClicks.termRate=n;
   case "Left CPS","Right CPS"->HeldClicks.rate(name,n);
   case "Poison target"->poisonTarget=n;
   case "Pearl threshold"->pearlThreshold=n;
   case "Refill delay"->pearlDelay=n;
   case "Heal below"->Combat.threshold=n;
   case "Block duration"->Combat.duration=n;
   case "Clicks per second"->Loot.cps=n;
   case "First click delay"->Loot.firstDelay=n;
   case "Random delay"->Loot.randomDelay=n;
   case "Roster scale"->Roster.cfg.scale=n/100f;
   case "Panel opacity"->Roster.cfg.backgroundOpacity=n;
   case "Row limit"->Roster.cfg.maxRows=n;
   case "Refresh interval"->Roster.cfg.refreshTicks=n;
   case "Minimum crowns"->Loot.minimum=n;
   case "ARR"->Handling.arr=n;
   case "DAS"->Handling.das=n;
   case "DCD"->Handling.dcd=n;
   case "SDF"->Handling.sdf=n;
   case "Snowtris volume"->fluxVolume=n;
   case "Pickup volume"->Pickup.volume=n;
   case "Health threshold"->Alerts.hp=n;
  }
  dirty=true;
 }
 void roster(){
  HudConfig c=Roster.cfg;
  group(15,"Player roster","Player roster","Match only. Up to 21 players.",c.enabled,()->c.enabled=!c.enabled,()->{
   bind(8,"Toggle roster","Show or hide the player panel",rosterKey);
   bind(9,"Roster settings","Also available with /ravenhud",rosterMenu);
   add(15,"Refresh interval","20 ticks per second",c.refreshTicks+" ticks",()->{});
   add(15,"Hide with Tab","Avoid covering the vanilla player list",c.hideWithTab,()->c.hideWithTab=!c.hideWithTab);
  });
  group(15,"Panel layout","Panel layout","Scale, opacity and row spacing",null,null,()->{
   add(15,"Roster scale","Size before auto fit",current("Roster scale")+"%",()->{});
   add(15,"Panel opacity","Background strength",c.backgroundOpacity+"%",()->{});
   add(15,"Row limit","Up to 21 players after sorting",c.maxRows,()->{});
   add(15,"Compact rows","Tighter columns and smaller gear",c.compact,()->c.compact=!c.compact);
   add(15,"Auto fit","Shrink the panel to fit your screen",c.autoFit,()->c.autoFit=!c.autoFit);
  });
  group(15,"Columns","Columns","Choose which player details appear",null,null,()->{
   add(15,"Class icons","Draw a class emblem before the name",c.showIcons,()->c.showIcons=!c.showIcons);
   add(15,"Class name","Show class names",c.showClass,()->c.showClass=!c.showClass);
   add(15,"Level","Show known levels in the roster",c.showLevel,()->c.showLevel=!c.showLevel);
   add(15,"Tab levels","Show known levels in the match player list",c.tabLevels,()->c.tabLevels=!c.tabLevels);
   add(15,"Player health","Show known HP",c.showHp,()->c.showHp=!c.showHp);
   add(15,"Health fallback","Use entity HP when scores are missing",c.entityHealth,()->c.entityHealth=!c.entityHealth);
   add(15,"Distance","Show distance to loaded players",c.showDist,()->c.showDist=!c.showDist);
  });
  group(15,"Players & sorting","Players & sorting","Filters, party priority and order",null,null,()->{
   add(15,"Sort by","Order within each group",c.sortMode,()->c.sortMode=c.sortMode.next());
   add(15,"Show yourself","Include your own row",c.showSelf,()->c.showSelf=!c.showSelf);
   add(15,"Detect teams","Match scoreboard teams",c.teamDetection,()->c.teamDetection=!c.teamDetection);
   add(15,"Team only","Only allies and optionally yourself",c.teamOnly,()->c.teamOnly=!c.teamOnly);
   add(15,"Show teammates","Include allies in the full list",c.showTeammates,()->c.showTeammates=!c.showTeammates);
   add(15,"Team first","List allies above other players",c.teammatesFirst,()->c.teammatesFirst=!c.teammatesFirst);
   add(15,"Show eliminated","Cross out eliminated players",c.showEliminated,()->c.showEliminated=!c.showEliminated);
   add(15,"Eliminated last","Place eliminated players at the bottom",c.eliminatedLast,()->c.eliminatedLast=!c.eliminatedLast);
   add(15,"Filter tab entries","Skip non-player entries",c.hideFakeTabEntries,()->c.hideFakeTabEntries=!c.hideFakeTabEntries);
   add(15,"Nearby only","Hide players who are too far away to be loaded",c.nearbyOnly,()->c.nearbyOnly=!c.nearbyOnly);
  });
  group(15,"Equipment","Equipment","Armor, weapons and rarity colors",c.showGear,()->c.showGear=!c.showGear,()->{
   add(15,"Rarity colors","Tint each gear slot by rarity",c.rarityBackgrounds,()->c.rarityBackgrounds=!c.rarityBackgrounds);
   add(15,"Remember equipment","Keep gear when players leave view",c.keepLastSeenGear,()->c.keepLastSeenGear=!c.keepLastSeenGear);
   add(15,"Flag cached gear","Gold line under last known gear",c.showGearAge,()->c.showGearAge=!c.showGearAge);
   var slots=List.of("HEAD","CHEST","LEGS","FEET","MAINHAND","OFFHAND");
   for(String slot:slots)add(15,switch(slot){case "HEAD"->"Helmet";case "CHEST"->"Chestplate";case "LEGS"->"Leggings";case "FEET"->"Boots";case "MAINHAND"->"Main hand";default->"Off hand";},"Show slot in roster",c.gearSlots.contains(slot),()->{
    if(!c.gearSlots.remove(slot)){c.gearSlots.add(slot);c.gearSlots.sort(Comparator.comparingInt(slots::indexOf));}
   });
  });
 }
 static final class MapOptions {
  static void size(Menu parent){com.seniors.ravengardplus.client.minimap.MinimapSizeScreen.open(parent);}
  static void open(Menu parent){net.minecraft.client.Minecraft.getInstance().gui.setScreen(com.seniors.ravengardplus.client.config.RavengardConfig.createScreen(parent));}
 }
 void ravengard(){
  group(0,"Player ESP","Player ESP","Highlights players and corpses",enabled,()->enabled=!enabled,()->{
   bind(2,"Toggle ESP","Key for player and corpse outlines",espKey);
   add(0,"Living players","Outline living players",alive,()->alive=!alive);
   add(0,"Invisible players","Include hidden players",invisible,()->invisible=!invisible);
   add(0,"Teammates","Include scoreboard allies",allies,()->allies=!allies);
   color(0,Palette.ALIVE);color(0,Palette.TEAM);
  });
  group(0,"Corpse ESP","Corpses",enabled?"Outline bodies":"Requires Player ESP",dead,()->dead=!dead,()->{
   color(0,Palette.CORPSE);
  });
  group(0,"Chest ESP","Chest ESP","Highlights through walls",Chests.enabled,()->Chests.enabled=!Chests.enabled,()->{
   color(0,Palette.CHEST);
  });
  group(0,"Floor loot ESP","Floor loot ESP","Highlights on floor and wall items",floorLoot,()->floorLoot=!floorLoot,()->{
   add(0,"Show marker icon","Floor loot diamond only. Keep the outline.",floorMarker,()->floorMarker=!floorMarker);
   color(0,Palette.FLOOR);
  });
  group(0,"Escape portal ESP","Escape portal ESP","Highlight exit portals through walls",portals,()->portals=!portals,()->{
   color(0,Palette.PORTAL);
  });
  if(page()==15||flat())roster();
  group(9,"Looter filter","Looter filter","Minimum crowns",null,null,()->{
   add(9,"Minimum crowns","Per item, 0 to 100. Drag or scroll",Loot.minimum+" crowns",()->{});
  });
  group(9,"Rarity override","Rarity override","Let qualifying items bypass minimum crowns",Loot.override,()->Loot.override=!Loot.override,()->{
   add(9,"Override rarity","This rarity and above bypass the price filter",Loot.tier.label,()->Loot.tier=Loot.tier.next());
  });
  group(9,"Opened containers","Hide opened chests/corpses","Hide containers you opened in this world",Opened.hide,()->Opened.hide=!Opened.hide,()->{
   add(9,"Clear opened list","Forget opened containers in all worlds","Clear",Opened::clear);
  });
  group(10,"Smart Loot","Smart Loot",Loot.available?"One stack per click. Turns off Auto Loot.":"Requires Ravengard Plus",Loot.mode==Loot.Mode.SMART,()->Loot.toggle(Loot.Mode.SMART),()->{
   add(10,"Mouse button",Loot.button==1?"Left = Smart Loot. Ctrl + left = normal":"Click anywhere in a supported chest",Loot.name(),Loot::cycle);
  });
  group(10,"Auto Loot","Auto Loot",Loot.available?"Replaces Smart Loot. Hold Ctrl to pause.":"Requires Ravengard Plus",Loot.mode==Loot.Mode.AUTO,()->Loot.toggle(Loot.Mode.AUTO),()->{
   add(10,"Clicks per second","Maximum transfers per second",Loot.cps+" CPS",()->{});
   add(10,"Random delay","Add 0 to this delay between moves",Loot.randomDelay+" ms",()->{});
   add(10,"First click delay","Wait after opening a container",Loot.firstDelay+" ms",()->{});
  });
  group(10,"Shared loot settings","Shared loot settings","Filters and requirements for both modes",null,null,()->{
   add(10,"Ravengard Plus","Rank by Crown value times count",Loot.available?"Installed":"Download",()->{
    if(!Loot.available)net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(this,java.net.URI.create("https://modrinth.com/mod/ravengardplus"),false);
   });
   add(10,"Chest filter","Ravengard bodies and chests","On",()->{});
   add(10,"Loot filters","Minimum crowns and rarity override","Chests >",()->{
    expanded.add("Looter filter");expanded.add("Rarity override");navigate(9);scroll=0;
   });
  });
  group(10,"Crafting materials","Take crafting materials","Include items with no crown value",Loot.takeCraftingMaterials,()->Loot.takeCraftingMaterials=!Loot.takeCraftingMaterials,()->{
   add(10,"Crafting material rarity","Take this rarity and above",Loot.materialTier.label,()->Loot.materialTier=Loot.materialTier.next());
  });
  group(11,"Rare loot alert","Pickup alert","Alert on inventory gains in Ravengard",Pickup.enabled,()->Pickup.enabled=!Pickup.enabled,()->{
   add(11,"Pickup rarity","Notify at this tier and above",Pickup.threshold.label,()->Pickup.threshold=Pickup.threshold.next());
   add(11,"Pickup sound","Play a sound when loot arrives",Pickup.sound,()->Pickup.sound=!Pickup.sound);
   add(11,"Pickup tone","Cycle vanilla pickup sounds",Alerts.tones[Pickup.tone],()->Pickup.tone=(Pickup.tone+1)%Alerts.tones.length);
   add(11,"Pickup volume","Click the number to type or drag the bar",Pickup.volume+"%",()->{});
   add(11,"Pickup title","Show a large title when loot arrives",Pickup.show,()->Pickup.show=!Pickup.show);
   add(11,"Pickup text",Pickup.title,"Edit",()->edit(4));
   color(11,Palette.PICKUP);
  });
  group(16,"Auto wand","Auto wand","Cast at aimed enemies within 13 blocks",Combat.wand,()->Combat.wand=!Combat.wand,()->{
   add(16,"Target mobs","Include mobs as well as enemy players",Combat.mobs,()->Combat.mobs=!Combat.mobs);
   add(16,"Wand cooldown","Skip wands with no readable cooldown","From lore",()->{});
  });
  group(16,"Auto heal","Auto heal","Use a ready healing ability at low HP",Combat.heal,()->Combat.heal=!Combat.heal,()->{
   add(16,"Heal below","Percent of maximum health",Combat.threshold+"%",()->{});
  });
  group(16,"Auto block","Auto block","Shield after attacking a player with stamina",Combat.guard,()->Combat.guard=!Combat.guard,()->{
   add(16,"Block duration","Hold shield, then restore slot",Combat.duration+" ms",()->{});
  });
  if(Loot.available){
   add(17,"Minimap size","Adjust Ravengard Plus map scale","Edit",()->MapOptions.size(this));
   add(17,"Map settings","Ravengard Plus center marker and opacity","Open",()->MapOptions.open(this));
  }
  add(18,"Target health","Name, HP, bar, colors and position   /thp","Settings",()->minecraft.gui.setScreen(dev.targethealth.client.TargetHealthFeature.configScreen(this)));
  add(18,"Last hit damage","Estimated HP lost below the target bar",LastHit.enabled,()->LastHit.enabled=!LastHit.enabled);
  add(18,"Align hotbar and bars","Align health, stamina and item slots",align,()->align=!align);
  group(11,"Health warning","Health alert","Warn once when HP falls below the limit",Alerts.enabled,()->Alerts.enabled=!Alerts.enabled,()->{
   add(11,"Health threshold","Click the number to type or drag the bar",Math.min(Alerts.hp,Alerts.maximum())+" HP",()->{});
   add(11,"Alert title",Alerts.title,"Edit",()->edit(3));
   color(11,Palette.ALERT);
   add(11,"Alert sound","Play a sound with the title",Alerts.sound,()->Alerts.sound=!Alerts.sound);
   add(11,"Sound choice","Click to cycle vanilla sounds",Alerts.tones[Alerts.tone],()->Alerts.tone=(Alerts.tone+1)%Alerts.tones.length);
  });
 }
 void collect(){
  if(!dirty)return;
  paint=true;
  dirty=false;rows.clear();
  var k=KastSize.getConfig();
  ravengard();
  add(1,"Stretch view","Change the camera aspect ratio",k.enabled,()->k.enabled=!k.enabled);
  add(1,"Aspect preset","Click to cycle standard ratios",k.useCustomAspect?"Custom":k.getPresetEnum().getDisplayName(),()->{
   var a=AspectPreset.values();k.setPreset(a[(k.getPresetEnum().ordinal()+1)%a.length]);k.useCustomAspect=false;});
  add(1,"Custom ratio","Use the aspect slider",k.useCustomAspect,()->k.useCustomAspect=!k.useCustomAspect);
  add(1,"Aspect slider","Type or drag to set 1.00 to 3.00",String.format(Locale.ROOT,"%.2f",k.customAspect),()->{});
  add(1,"Disable camera shake","Steadier view during damage",k.disableCameraShake,()->k.disableCameraShake=!k.disableCameraShake);
  add(1,"Chat feedback","KastSize messages",k.showChatMessages,()->k.showChatMessages=!k.showChatMessages);
  add(21,"Snowtris","Falling blocks  /  40-line sprint","Play",()->minecraft.gui.setScreen(new Flux(this)));
  add(21,"Snowtris volume","Snowtris effects only. Set to 0 for silence.",fluxVolume+"%",()->{});
  Handling.rows(this);
  add(2,"Status bar","Compact in-game readout",hud,()->hud=!hud);
  add(2,"Frame rate","Frames per second",fps,()->fps=!fps);
  add(2,"Coordinates","Show your block position",coords,()->coords=!coords);
  add(2,"Session timer","Minutes since connecting",timer,()->timer=!timer);
  add(2,"Edit layout","Drag widgets and toggle grid snapping","/nic hud",()->minecraft.gui.setScreen(new Layout(this)));
  add(2,"Server TPS","Estimated from world time updates",tps,()->tps=!tps);
  add(2,"Restart timer","Start a new split","Reset",()->Client.start=System.nanoTime());
  if(flat())add(3,"Cosmetics","Daily shop, wardrobe and N-Bucks  /nic shop","Open",()->Cosmetics.shop.accept(this));
  Styles.rows(this);
  add(8,"Right-click to copy","Copy a whole message from open chat",copyChat,()->copyChat=!copyChat);
  add(8,"Copy confirmation","Show a brief message after copying",copyFeedback,()->copyFeedback=!copyFeedback);
  bind(1,"Open NIC","Always available with /nic",menuKey);
  bind(3,"KastSize menu","Standalone aspect controls",0);
  for(int i=0;i<ChatKeys.count;i++){
   final int n=i;
   String title="Command "+(n+1);
   String value=ChatKeys.messages[n];
   int code=ChatKeys.keys[n];
   String key=code==0?"Unbound":InputConstants.Type.KEYBOARD.getOrCreate(code).getDisplayName().getString();
   group(5,title,title,key+"   /   "+(value.isBlank()?"No command set":value),null,null,()->{
    add(5,"Command or message "+(n+1),value.isBlank()?"Enter a slash command or chat message":value,"Edit",()->edit(COMMAND_BASE+n));
    bind(COMMAND_BASE+n,"Keybind "+(n+1),"Press to send this command or message in game",code);
   });
  }
  if(ChatKeys.count<ChatKeys.MAX)add(5,"Add command",ChatKeys.count+" of "+ChatKeys.MAX+" slots","+ Add",()->{
   if(ChatKeys.count>=ChatKeys.MAX)return;
   if(flat())navigate(5);
   expanded.add("Command "+(++ChatKeys.count));
   dirty=true;collect();scroll=Math.max(0,total()-LISTH);
  });
  Scout.settings(this);
  bind(7,"Hold to zoom","Press a key to assign it",Zoom.key);
  add(7,"Magnification","Type a starting zoom from 2 to 16",Zoom.base+"x",()->number("Magnification"));
  add(7,"Scroll to adjust","Use the wheel while zoomed",Zoom.scroll,()->Zoom.scroll=!Zoom.scroll);
  add(7,"Smooth transition","Ease in and out of zoom",Zoom.smooth,()->Zoom.smooth=!Zoom.smooth);
  add(7,"Scale sensitivity","Reduce mouse movement as you zoom",Zoom.slow,()->Zoom.slow=!Zoom.slow);
  if(in(kuudraTabs,tab)||flat())kuudra();
  if(flat()&&matches("Ravengard Material finder crafting materials"))
   add(22,"Material finder","Find salvage sources","Open",()->navigate(22));
  sortFeatures();
  clampScroll();
 }
 // Sort visible feature names as units. Their controls keep the order defined by the feature.
 private void sortFeatures(){
  if(flat()){
   rows.sort(Comparator.comparing(Row::title,String.CASE_INSENSITIVE_ORDER));
   return;
  }
  if(tab==5)return; // Keep numbered commands in slot order and Add last.
  var features=new ArrayList<List<Row>>();
  for(Row row:rows){
   if(!row.child||features.isEmpty())features.add(new ArrayList<>());
   features.getLast().add(row);
  }
  features.sort(Comparator.comparing(group->group.getFirst().displayName(),String.CASE_INSENSITIVE_ORDER));
  rows.clear();
  for(var group:features)rows.addAll(group);
 }
 double height(Row r){return grid(r)?240:tab==3&&!flat()?53:slider(r.title)||r.title.equals("Aspect slider")?87:70;}
 double panelX(){return previewing()?SIDE+PIC:SIDE;}
 double panelW(){return Hd.W-panelX();}
 static final int LIST=TOP+67,LISTH=Hd.H-LIST-12;
 double total(){double sum=0;for(Row r:rows)sum+=height(r);return sum+4;}
 void clampScroll(){scroll=Math.clamp(scroll,0,Math.max(0,total()-LISTH));}
 boolean grid(Row r){return !flat()&&r.tab==3&&r.title.equals("Theme");}
 static double sideY(int i){return TOP+47+i*45+(i>=3?40:0)+(i>=8?40:0);}
 static String subName(int[] pages,int i){return pages==raven?ravenNames[i]:category(pages[i]);}
 static double tabWidth(int[] pages,int i){return Hd.width(subName(pages,i),16,true)+23;}
 static double tabX(int[] pages,int i){
  double x=SIDE+17;
  for(int k=0;k<i;k++)x+=tabWidth(pages,k)+2;
  return x;
 }
 boolean hit(double x,double y,double w,double h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
 void at(double x,double y){
  var window=minecraft==null?null:minecraft.getWindow();
  if(window==null)return;
  int w=window.getWidth(),h=window.getHeight();
  double was=scale;
  scale=Math.max(.1,Math.min((w-28)/(double)Hd.W,(h-28)/(double)Hd.H));
  if(scale!=was)dirty=true;
  left=(int)((w-Hd.W*scale)/2);top=(int)((h-Hd.H*scale)/2);
  mx=(x*window.getGuiScale()-left)/scale;my=(y*window.getGuiScale()-top)/scale;
 }
 boolean groups(){return !flat()&&rows.stream().anyMatch(r->r.header!=null);}
 int subAt(){
  int[] pages=pages();
  if(pages!=null&&!flat())for(int i=0;i<pages.length;i++)
   if(hit(tabX(pages,i),TOP+14,tabWidth(pages,i),37))return pages[i];
  return -1;
 }
 int presetAt(double y){
  int i=(int)((mx-SIDE-20)/189),j=(int)((my-y-8)/46);
  return i>=0&&i<5&&j>=0&&j<5&&hit(SIDE+20+i*189,y+8+j*46,181,39)?j*5+i:-1;
 }
 int under(){
  for(int i=0;i<order.length;i++)if(hit(10,sideY(i),SIDE-20,41))return 1+i;
  if(my<TOP)return mx>=1137?50:mx>=760?51:previewAllowed()&&mx>=635?52:hit(486,17,137,42)?54:0;
  int sub=subAt();if(sub>=0)return 60+sub;
  if(!wide()&&my>=LIST&&my<Hd.H-12){
   double y=LIST-scroll;
   for(int i=0;i<rows.size();i++){
    Row r=rows.get(i);double h=height(r);
    if(hit(panelX()+16,y,panelW()-36,h-6))return grid(r)?2000+presetAt(y):100+i;
    y+=h;
   }
  }
  if(previewing())for(int i=0;i<spots.size();i++){Spot s=spots.get(i);if(mx<panelX()&&hit(s.x,s.y,s.w,s.h))return 1000+i;}
  return hit(Hd.W-128,TOP+12,112,40)?53:0;
 }
 boolean wide(){return tab==FINDER&&!flat();}
 public void extractRenderState(GuiGraphicsExtractor g,int x,int y,float dt){
  at(x,y);
  boolean fresh=dirty;
  collect();
  int now=under();
  if(fresh||paint||now!=hovered||wide()){hovered=now;paint=false;draw(fresh);}
  g.fill(0,0,width,height,0x99050912);
  view.show(g,left,top);
  if(now>=100&&now<1000&&editing<0){
   Row r=rows.get(now-100);
   if(cut(r)||materialLocked(r)||tab==3&&swatch(r)){
    String tip=materialLocked(r)?"Enable Take crafting materials first.":r.hint;
    g.setTooltipForNextFrame(font.split(Component.literal(tip),Math.min(260,width-20)),x,y);
   }
  }
 }
 double hintWidth(Row r){return panelW()-92-(r.child?23:0)-(r.header!=null?32:0)-controlWidth(r);}
 boolean cut(Row r){return Hd.width(r.hint,15,false)>hintWidth(r);}
 double controlWidth(Row r){return slider(r.title)||r.title.equals("Aspect slider")?112:r.value.equals("true")||r.value.equals("false")?54:r.value.isBlank()?0:Math.min(240,Hd.width(r.value,16,true)+(swatch(r)?62:40));}
 static boolean swatch(Row r){return r.title.endsWith(" color")&&r.value.matches("#[0-9A-F]{6}");}
 void draw(boolean fresh){
  Hd.Theme t=Hd.theme();Hd h=view;
  h.begin(Hd.W,Hd.H,scale);
  h.g.clip(new java.awt.geom.RoundRectangle2D.Double(0,0,Hd.W,Hd.H,28,28));
  h.rect(0,0,Hd.W,Hd.H,t.page());
  if(wide()){
   h.g.translate(SIDE,LIST);
   Finder.draw(h,Hd.W-SIDE,Hd.H-LIST,mx-SIDE,my-LIST);
   h.g.translate(-SIDE,-LIST);
  }else{
   if(previewing())preview(h,fresh);
   list(h,t);
  }
  h.rect(0,TOP,SIDE,Hd.H-TOP,t.side());h.rect(SIDE-1,TOP,1,Hd.H-TOP,t.line());
  int sideText=Styles.ink(t.side()),sa=Styles.visible(t.accent(),t.side());
  for(int i=0;i<order.length;i++){
   double y=sideY(i);
   for(int j=0;j<headings.length;j++)if(headings[j]==i)h.text(headingNames[j],25,y-26,13,true,Styles.mix(t.side(),sideText,.62));
   boolean on=order[i]==section(tab)&&!flat();
   if(on||hovered==1+i)h.round(11,y,SIDE-22,41,9,Styles.mix(t.side(),sa,on?.18:.08));
   if(on)h.round(11,y+9,4,23,2,sa);
   int ink=on?sa:sideText;
   if(order[i]==5)h.text(">_",25,y+10,17,true,ink);
   else Icons.draw(h,order[i],26,y+11,19,on?sa:Styles.mix(t.side(),sideText,.78));
   h.text(sideName(order[i]),57,y+10,17,on,ink);
  }
  h.rect(0,0,Hd.W,TOP,t.bar());h.rect(0,TOP-1,Hd.W,1,t.line());
  int a=Styles.visible(t.accent(),t.bar()),fg=Styles.ink(t.bar());
  wither(h,a);
  h.text("NECRONISCOOL",94,24,23,true,fg);
  double badge=108+Hd.width("NECRONISCOOL",23,true);
  h.round(badge,24,64,28,7,Styles.mix(t.bar(),a,.14));h.center(MOD_VERSION,badge+32,29,15,true,a);
  if(theme==4&&!saveError)for(int i=0;i<3;i++){
   double x=420+27*i,y=22+(i*17)%23;
   h.rect(x,0,1.5,y,0x99ffce89);h.round(x-5,y,12,12,6,i%2==0?a:0xff9aefbd);
  }
  if(saveError)h.right("Save failed",475,29,15,true,fg);
  h.round(486,17,137,42,9,Styles.mix(t.bar(),a,hovered==54?.33:.15));
  h.stroke(Hd.path(false,502,31,506,36,511,28,516,36,520,31,518,43,504,43,502,31),2,a);
  h.text("Cosmetics",530,28,16,true,a);
  if(previewAllowed()){
   h.round(635,17,113,42,9,Styles.mix(t.bar(),a,previewing()?.26:hovered==52?.18:.08));
   h.center(previewing()?"Hide preview":"Preview",691,28,16,true,a);
  }
  h.round(760,16,365,44,10,searching?a:Styles.mix(t.bar(),fg,.18));
  h.round(761.5,17.5,362,41,9,t.page());
  h.stroke(new java.awt.geom.Ellipse2D.Double(776,29,14,14),2,t.muted());h.line(788,41,794,47,2,t.muted());
  if(searching||!search.getValue().isEmpty())typed(h,search,806,27,269,17,searching,t);
  else h.text("Search settings",806,27,17,false,t.muted());
  if(!search.getValue().isEmpty())cross(h,1102,38,5,t.text());
  else if(!searching)h.right("Ctrl + F",1109,29,14,true,t.muted());
  h.round(1137,17,44,42,9,Styles.mix(t.bar(),fg,hovered==50?.22:.08));
  cross(h,1159,38,7,fg);
  h.rect(SIDE,TOP,Hd.W-SIDE,LIST-TOP,t.page());
  if(!flat()&&pages()!=null){
   int[] pages=pages();
   for(int i=0;i<pages.length;i++){
    double x=tabX(pages,i),w=tabWidth(pages,i);
    boolean on=pages[i]==tab;
    if(on||hovered==60+pages[i])h.round(x,TOP+14,w,37,8,on?t.hover():Styles.mix(t.page(),t.text(),.06));
    h.center(subName(pages,i),x+w/2,TOP+22,16,true,on?t.accent():t.muted());
    if(on)h.round(x+10,TOP+49,w-20,2,1,t.accent());
   }
  }else h.text(flat()?rows.size()+" results":category(tab),SIDE+23,TOP+21,20,true,t.text());
  if(groups())h.right(pageExpanded()?"Collapse all":"Expand all",Hd.W-24,TOP+23,15,true,hovered==53?t.text():t.accent());
  if(tab==3&&!flat())h.right("Theme   /   "+themes[theme],Hd.W-28,TOP+23,16,true,t.accent());
  h.end();
 }
 // Use the mod icon's alpha for a slim theme-colored silhouette behind the faces.
 static final java.awt.image.BufferedImage WITHER=loadWither();
 private static java.awt.image.BufferedImage emblem;
 private static int emblemAccent;
 private static java.awt.image.BufferedImage loadWither(){
  try(var stream=Menu.class.getResourceAsStream("/assets/snowrainplus/icon.png")){
   if(stream==null)return null;
   var src=javax.imageio.ImageIO.read(stream);
   if(src==null)return null;
   while(src.getWidth()>160){
    int n=Math.max(160,src.getWidth()/2);
    var next=new java.awt.image.BufferedImage(n,n,java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);
    var g=next.createGraphics();
    g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    g.drawImage(src,0,0,n,n,null);
    g.dispose();
    src=next;
   }
   return src;
  }catch(java.io.IOException e){return null;}
 }
 static void wither(Hd h,int accent){
  if(WITHER==null)return;
  if(emblem==null||emblemAccent!=accent){
   emblemAccent=accent;
   emblem=new java.awt.image.BufferedImage(168,168,java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);
   var g=emblem.createGraphics();
   for(int x=-4;x<=4;x++)for(int y=-4;y<=4;y++)
    if(x*x+y*y<=16)g.drawImage(WITHER,4+x,4+y,null);
   g.setComposite(java.awt.AlphaComposite.SrcIn);
   g.setColor(new java.awt.Color(accent));
   g.fillRect(0,0,168,168);
   g.setComposite(java.awt.AlphaComposite.SrcOver);
   g.drawImage(WITHER,4,4,null);
   g.dispose();
  }
  var g=(java.awt.Graphics2D)h.g.create();
  g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
  g.drawImage(emblem,15,4,68,68,null);
  g.dispose();
 }
 static void cross(Hd h,double x,double y,double r,int c){h.line(x-r,y-r,x+r,y+r,2,c);h.line(x+r,y-r,x-r,y+r,2,c);}
 void preview(Hd h,boolean fresh){
  double factor=LISTH/672d,px=SIDE+(PIC-PIC*factor)/2;
  if(fresh||picture.image==null||picture.scale!=scale*factor||tab==11){
   spots.clear();
   picture.begin(PIC,672,scale*factor);
   picture.g.clipRect(0,0,PIC,672);
   try{
    Hot hot=(title,x,y,w,height)->spots.add(new Spot(title,px+x*factor,LIST+y*factor,w*factor,height*factor));
    if(tab>=P2&&tab<=P4)KuudraHud.preview(picture,hot,tab);
    else if(Set.of(0,17,16,10,9,11,20).contains(tab))SceneA.draw(picture,tab,hot);else SceneB.draw(picture,tab,hot);
   }catch(RuntimeException|LinkageError e){org.slf4j.LoggerFactory.getLogger("NIC").warn("Preview of page {} failed",tab,e);}
   picture.end();
  }
  var at=new java.awt.geom.AffineTransform();at.translate(px,LIST);at.scale(1/scale,1/scale);
  h.g.drawImage(picture.image,at,null);
  if(hovered>=1000&&hovered-1000<spots.size()){Spot s=spots.get(hovered-1000);h.frame(s.x,s.y,s.w,s.h,1.5,Hd.theme().accent());}
  h.rect(SIDE+PIC,TOP,1,Hd.H-TOP,Hd.theme().line());
 }
 /** What is being typed, with its cursor. The end stays in view. */
 void typed(Hd h,EditBox box,double x,double y,double w,double size,boolean active,Hd.Theme t){
  String s=box.getValue();
  int cursor=Math.min(box.getCursorPosition(),s.length()),from=0;
  while(from<cursor&&Hd.width(s.substring(from,cursor),size,false)>w-4)from++;
  String shown=s.substring(from);
  while(!shown.isEmpty()&&Hd.width(shown,size,false)>w)shown=shown.substring(0,shown.length()-1);
  if(active&&!box.getHighlighted().isEmpty())h.rect(x-2,y-1,Hd.width(shown,size,false)+4,size+5,t.accent()&0xffffff|0x55000000);
  h.text(shown,x,y,size,false,t.text());
  if(active&&System.currentTimeMillis()/500%2==0)h.rect(x+Hd.width(s.substring(from,cursor),size,false),y-1,1.5,size+4,t.accent());
 }
 void list(Hd h,Hd.Theme t){
  double x=panelX(),w=panelW();
  if(rows.isEmpty())h.text("Nothing found. Try another word.",x+20,LIST+16,14,false,t.muted());
  var clip=h.g.getClip();h.g.clip(new java.awt.geom.Rectangle2D.Double(x,LIST,w,LISTH));
  double y=LIST-scroll;
  for(Row r:rows){
   double height=height(r);
   if(y+height>LIST&&y<Hd.H-12)row(h,t,r,x,y,w,height);
   y+=height;
  }
  h.g.setClip(clip);
  if(total()>LISTH){
   double size=thumbSize();
   h.rect(Hd.W-7,LIST,4,LISTH-6,t.line());h.rect(Hd.W-7,thumbTop(),4,size,scrollDragging?t.accent():t.muted());
  }
 }
 double thumbSize(){return Math.max(36,(LISTH-6)*LISTH/total());}
 double thumbTop(){return LIST+(LISTH-6-thumbSize())*scroll/Math.max(1,total()-LISTH);}
 void row(Hd h,Hd.Theme t,Row r,double x,double y,double w,double height){
  if(grid(r)){
   for(int i=0;i<themes.length;i++){
    var sample=i==Styles.CUSTOM?Styles.make(Palette.PAGE.rgb,Palette.SIDE.rgb,Palette.BAR.rgb,Palette.ACCENT.rgb):Styles.presets[i];
    int a=sample.accent();
    double xx=SIDE+20+(i%5)*189,yy=y+8+(i/5)*46;
    h.round(xx,yy,181,39,9,i==theme?a:hovered==2000+i?t.text():t.line());
    h.round(xx+2,yy+2,177,35,7,sample.page());
    h.round(xx+12,yy+11,17,17,9,a);
    h.text(themes[i],xx+40,yy+10,16,true,sample.text());
    if(i==theme)h.stroke(Hd.path(false,xx+152,yy+19,xx+157,yy+24,xx+167,yy+14),2.5,a);
   }
   return;
  }
  boolean locked=materialLocked(r),hot=my>=LIST&&hit(x+16,y,w-36,height-6),lit=r.title.equals(flash)&&System.nanoTime()<flashUntil;
  double tx=x+36+(r.child?23:0),end=x+w-37,mid=y+(height-6)/2;
  int rowBg=lit?Styles.mix(t.page(),t.accent(),.22):hot&&!locked?t.hover():Styles.mix(t.page(),t.text(),r.child?.039:.071);
  h.round(tx-18,y,end-tx+36,height-6,10,rowBg);
  if(r.child)h.round(x+27,y+4,2,height-14,1,Styles.mix(t.page(),t.accent(),.42));
  if(r.header!=null){
   double cx=tx+5;boolean open=expanded.contains(r.header.name);
   h.stroke(open?Hd.path(false,cx-6,mid-3,cx,mid+3,cx+6,mid-3):Hd.path(false,cx-3,mid-6,cx+3,mid,cx-3,mid+6),2.5,t.accent());
   tx+=30;
  }
  boolean compact=tab==3&&!flat();
  String title=r.displayName();
  double room=end-controlWidth(r)-tx-16;
  h.text(Hd.fit(title,room,18,true),tx,compact||r.hint.isBlank()?mid-11:y+10,18,true,locked?t.muted():t.text());
  if(flat()){
   double start=tx+Hd.width(title,18,true)+18;
   if(start<tx+room)h.text(Hd.fit(r.location,tx+room-start,14,false),start,y+13,14,false,t.accent());
  }else if(r.header!=null&&!title.equals(r.title)&&!previewing()&&!r.title.equals("Corpses")){
   double start=tx+Hd.width(title,18,true)+18;
   if(start<tx+room)h.text(Hd.fit(r.title,tx+room-start,14,false),start,y+13,14,false,t.muted());
  }
  if(editingRow(r)){
   h.round(tx-6,y+33,end-tx-120,27,6,t.page());
   typed(h,editor,tx,y+36,end-tx-136,16,true,t);
   h.right(editing==NUMBER?numberHelp():editing==RAT_SIZE&&ratTenths()<0?"0-2, step 0.1":editing==SWING&&!validWindow()?"100-1000 ms":"Enter saves",end,y+36,15,true,t.accent());return;
  }
  if(compact){
   if(!swatch(r))h.text(Hd.fit(r.hint,hintWidth(r)-174,15,false),tx+174,mid-9,15,false,t.muted());
  }else h.text(Hd.fit(r.hint,hintWidth(r),15,false),tx,y+35,15,false,t.muted());
  if(slider(r.title)||r.title.equals("Aspect slider")){
   boolean aspect=r.title.equals("Aspect slider");
   h.right(r.value,end,y+11,16,true,t.accent());
   double part=aspect?(KastSize.getConfig().customAspect-1)/2:(current(r.title)-min(r.title))/(double)Math.max(1,max(r.title)-min(r.title));
   double offset=(end-tx)*Math.clamp(part,0,1);
   h.round(tx,y+61,end-tx,6,3,t.line());h.round(tx,y+61,offset,6,3,t.accent());
   h.round(tx+offset-8,y+56,16,16,8,t.accent());
  }else if(r.value.equals("true")||r.value.equals("false")){
   boolean on=r.value.equals("true");
   h.round(end-50,mid-13,50,26,13,on?t.accent():Styles.mix(t.page(),t.text(),.23));
   h.round(end-(on?23:47),mid-10,20,20,10,on?t.onAccent():t.text());
  }else if(!r.value.isBlank()){
   String value=Hd.fit(r.value,170,16,true);
   if(INFO.contains(r.title)||r.title.equals("Ravengard Plus")&&Loot.available){h.right(value,end,mid-10,16,true,t.accent());return;}
   double full=Hd.width(value,16,true)+(swatch(r)?56:30);
   h.round(end-full,mid-18,full,36,8,t.page());
   if(swatch(r)){
    h.round(end-full+11,mid-9,18,18,6,t.muted());
    h.round(end-full+12.5,mid-7.5,15,15,5,0xff000000|Integer.parseInt(r.value.substring(1),16));
   }
   h.right(value,end-15,mid-10,16,true,locked?t.muted():t.accent());
  }
 }
 void ratio(){
  dirty=true;var k=KastSize.getConfig();k.useCustomAspect=true;
  k.customAspect=1+Math.round(Math.clamp((mx-sliderFrom)/sliderWidth,0,1)*200)/100f;
 }
 double sliderFrom,sliderWidth=1;
 void slide(){updateSlider(sliding,min(sliding)+(int)Math.round((mx-sliderFrom)*(max(sliding)-min(sliding))/sliderWidth));}
 boolean materialLocked(Row row){return row.title.equals("Crafting material rarity")&&!Loot.takeCraftingMaterials;}
 public boolean mouseClicked(MouseButtonEvent e,boolean twice){
  at(e.x(),e.y());collect();dirty=true;
  cancelEdit();
  boolean leftButton=e.button()==InputConstants.MOUSE_BUTTON_LEFT;
  listening=0;searching=false;search.setFocused(false);setFocused(null);
  if(!hit(0,0,Hd.W,Hd.H))return false;
  if(wide()&&mx>=SIDE&&my>=LIST)return Finder.click(mx-SIDE,my-LIST,e.button());
  if(!leftButton)return false;
  if(my<TOP){
   if(hit(1137,17,44,42)){onClose();return true;}
   if(hit(486,17,137,42)){Cosmetics.shop.accept(this);return true;}
   if(hit(635,17,113,42)&&previewAllowed()){previewOpen=!previewOpen;return true;}
   if(hit(760,16,365,44)){
    if(mx>=1084)search.setValue("");
    searching=true;setFocused(search);search.setFocused(true);search.moveCursorToEnd(false);
   }
   return true;
  }
  for(int i=0;i<order.length;i++)if(hit(10,sideY(i),SIDE-20,41)){
   navigate(order[i]==0?ravenPage:order[i]==6?kuudraPage:order[i]);return true;
  }
  if(mx<SIDE)return true;
  int sub=subAt();if(sub>=0){navigate(sub);return true;}
  if(groups()&&hit(Hd.W-128,TOP+12,112,40)){expandPage();return true;}
  if(my<LIST||my>=Hd.H-12)return true;
  if(mx<panelX()){
   for(int i=spots.size()-1;i>=0;i--){Spot s=spots.get(i);if(hit(s.x,s.y,s.w,s.h)){jump(s.title);return true;}}
   return true;
  }


  if(total()>LISTH&&mx>=Hd.W-12){
   scrollDragging=true;grab=my>=thumbTop()&&my<thumbTop()+thumbSize()?my-thumbTop():thumbSize()/2;
   scrollToMouse();return true;
  }
  double y=LIST-scroll;
  for(Row r:rows){
   double height=height(r);
   if(my>=y&&my<y+height-6&&mx>=panelX()+16+(r.child?23:0)&&mx<Hd.W-18){press(r,y);return true;}
   y+=height;
  }
  return true;
 }
 void press(Row r,double y){
  if(grid(r)){
   int i=presetAt(y);
   if(i>=0){theme=i;Prefs.save();}
   return;
  }
  double tx=panelX()+36+(r.child?23:0),end=Hd.W-37;
  if(r.header!=null&&(r.value.isBlank()||r.run==null||mx<end-60)){
   if(!expanded.add(r.header.name))expanded.remove(r.header.name);
   return;
  }
  if(flat()&&my<y+34&&mx>tx+Hd.width(r.title,18,true)&&mx<end-controlWidth(r)-14){reveal(r);return;}
  if(materialLocked(r))return;
  sliderFrom=tx;sliderWidth=end-tx;
  if((slider(r.title)||r.title.equals("Aspect slider"))&&my<y+50){number(r.title);return;}
  if(slider(r.title)){if(my>=y+50){sliding=r.title;slide();}return;}
  if(r.title.equals("Aspect slider")){if(my>=y+50){ratioDrag=true;ratio();}return;}
  if(r.run==null)return;
  r.run.run();
  if(r.tab==15){Roster.dirty=true;Roster.save();}
  if(editing>=0)return;
  Prefs.save();if(r.tab==1)KastSize.saveConfig();
 }
 void scrollToMouse(){scroll=(my-grab-LIST)*(total()-LISTH)/Math.max(1,LISTH-6-thumbSize());clampScroll();paint=true;}
 public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
  at(e.x(),e.y());
  if(scrollDragging)scrollToMouse();
  else if(sliding!=null)slide();
  else if(ratioDrag)ratio();
  else return false;
  return true;
 }
 public boolean mouseReleased(MouseButtonEvent e){
  if(sliding!=null){Roster.save();Prefs.save();}
  if(ratioDrag)KastSize.saveConfig();
  sliding=null;ratioDrag=scrollDragging=false;paint=true;return true;
 }
 public boolean mouseScrolled(double x,double y,double dx,double dy){
  at(x,y);
  if(mx<SIDE||my<LIST||my>=Hd.H-12||mx>=Hd.W)return true;
  if(wide()){Finder.scroll(mx-SIDE,my-LIST,dy);return true;}
  collect();
  scroll-=dy*70;clampScroll();paint=true;return true;
 }
 public boolean charTyped(CharacterEvent e){
  dirty=true;
  if(editing>=0){if(editing!=SWING||e.codepoint()>=48&&e.codepoint()<=57)editor.charTyped(e);return true;}
  if(searching){search.charTyped(e);return true;}
  return wide()&&Finder.type(e);
 }
 public boolean keyPressed(KeyEvent e){
  dirty=true;
  if(wide()&&!searching&&!(e.key()==InputConstants.KEY_F&&e.hasControlDown())&&Finder.key(e))return true;
  if(editing>=0){
   if(e.key()==InputConstants.KEY_ESCAPE)cancelEdit();
   else if(e.key()==InputConstants.KEY_RETURN||e.key()==InputConstants.KEY_NUMPADENTER)commit();
   else editor.keyPressed(e);
   return true;
  }
  if(e.key()==InputConstants.KEY_F&&e.hasControlDown()){
   listening=0;searching=true;
   setFocused(search);search.setFocused(true);
   search.moveCursorToEnd(false);search.setHighlightPos(0);
   return true;
  }
  if(listening!=0){
   int k=e.key();
   if(k==InputConstants.KEY_ESCAPE){listening=0;return true;}
   if(k==InputConstants.KEY_BACKSPACE||k==InputConstants.KEY_DELETE)k=0;
   else if(!Prefs.valid(k)){notice="Reserved key. Choose another.";return true;}
   if(k!=0&&listening>=COMMAND_BASE&&ChatKeys.messages[listening-COMMAND_BASE].isBlank()){notice="Enter a command or message first.";return true;}
   if(k!=0&&((listening!=8&&k==rosterKey)||(listening!=9&&k==rosterMenu)||(listening!=7&&k==Zoom.key)||duplicate(k)||(listening!=1&&k==menuKey)||(listening!=2&&k==espKey)||(listening!=3&&KastSizeClient.menuKey().matches(e)))){
    notice="Already assigned. Choose another.";return true;
   }
   if(listening==1)menuKey=k;
   else if(listening==2)espKey=k;
   else if(listening==10)Scout.key=k;
   else if(listening==11||listening==12)HeldClicks.bind(listening,k);
   else if(listening==8)rosterKey=k;
   else if(listening==9)rosterMenu=k;
   else if(listening==7)Zoom.key=k;
   else if(listening>=COMMAND_BASE)ChatKeys.keys[listening-COMMAND_BASE]=k;
   else KastSizeClient.bindMenu(k==0?InputConstants.UNKNOWN:InputConstants.getKey(e));
   listening=0;Prefs.save();return true;
  }
  if(searching){
   if(e.key()==InputConstants.KEY_ESCAPE||e.key()==InputConstants.KEY_RETURN){
    if(e.key()==InputConstants.KEY_ESCAPE)search.setValue("");
    searching=false;setFocused(null);search.setFocused(false);
   }else search.keyPressed(e);
   return true;
  }
  if(e.key()==InputConstants.KEY_ESCAPE){if(flat())search.setValue("");else onClose();return true;}
  return super.keyPressed(e);
 }
 public void removed(){rememberView();view.close();picture.close();Roster.save();cancelEdit();Prefs.save();KastSize.saveConfig();super.removed();}
}
