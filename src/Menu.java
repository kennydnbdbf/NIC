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

/** The /nic menu: pages on the left, a live preview in the middle, settings on the right. Drawn with Hd at the window's own pixels. */
public final class Menu extends Screen {
 record Section(String name,Runnable children){}
 record Row(int tab,String title,String hint,String value,Runnable run,Section header,boolean child,String location){}
 record Spot(String title,double x,double y,double w,double h){}
 static final int FINDER=22,SIDE=184,PIC=480,TOP=48;
 static final int[] order={0,17,16,10,9,FINDER,23,11,15,18,19,2,20,1,7,3,6,21,8,4};
 static final int[] headings={0,11,16};
 static final String[] headingNames={"Ravengard","Display","Other"};
 static final Set<String> INFO=Set.of("Runs","Runs restarted","Runs failed","Wand cooldown","Weapon speed","Shield status","Chest filter");
 final Set<String> expanded=new HashSet<>();
 boolean inSection;
 int childPage=-1;
 List<Row> rows=new ArrayList<>();
 int tab;
 double scroll;
 boolean ratioDrag;
 final double[] positions=new double[24];
 int page(){return tab;}
 static String category(int id){
  return switch(id){
   case 0->"ESP";case 1->"KastSize";case 2->"HUD";case 3->"Style";case 4->"Keys";case 6->"Kuudra";case 7->"Zoom";case 8->"Chat";case 9->"Chests";case 10->"Loot";
   case 11->"Alerts";case 15->"Player list";case 16->"Combat";case 17->"Map";case 18->"Health bars";case 19->"Killswitch";case 20->"Graphics";case 21->"Snowtris";
   case FINDER->"Material finder";case 23->"Salvage";default->"";
  };
 }
 void navigate(int destination){
  if(!flat())positions[tab]=scroll;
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
   if(r.title.equals(result.title)){scroll=y-60;break;}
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
 public Menu(){super(Component.literal("NECRONISCOOL"));}
 public boolean isPauseScreen(){return false;}
 void add(int i,String t,String h,Object v,Runnable r){
  if(childPage>=0)i=childPage;
  if(!flat()&&page()!=i)return;
  String category=category(i);
  String path=groupName.isEmpty()?category:category+" / "+groupName;
  if(!flat()||matches(path+" "+t+" "+h+" "+v))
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
   inSection=true;
   try{header.children.run();}finally{inSection=false;}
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
 int listening,editing=-1;
 boolean dirty=true;
 static final String[] themes={"Orchid","Glacier","Iris","Mint","Christmas"};
 EditBox search,editor;
 protected void init(){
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
 void edit(int id){
  editing=id;searching=false;listening=0;
  editor.setMaxLength(id==4?32:id==3?64:256);
  editor.setValue(id==4?Pickup.title:id==3?Alerts.title:ChatKeys.messages[id]);
  setFocused(editor);editor.setFocused(true);
  editor.moveCursorToEnd(false);editor.setHighlightPos(0);
 }
 void cancelEdit(){
  if(editing<0)return;
  editing=-1;editor.setFocused(false);setFocused(null);dirty=true;
 }
 void commit(){
  String value=editor.getValue();
  if(editing==4)Pickup.title=value.isBlank()?Pickup.DEFAULT:value;
  else if(editing==3)Alerts.title=value.isBlank()?Alerts.DEFAULT:value.strip();
  else{
   if(!value.isBlank()&&!ChatKeys.validText(value))return;
   ChatKeys.messages[editing]=value.strip();
   if(value.isBlank())ChatKeys.keys[editing]=0;
  }
  cancelEdit();Prefs.save();
 }
 boolean editingRow(Row r){
  if(editing<0)return false;
  return r.title.equals(editing==4?"Pickup text":editing==3?"Alert title":"Message "+(editing+1));
 }
 boolean duplicate(int k){for(int i=0;i<3;i++)if(listening!=4+i&&ChatKeys.keys[i]==k)return true;return false;}
 String notice="";
 void bind(int id,String name,String hint,int code){
  String key=id==3?KastSizeClient.menuKey().getTranslatedKeyMessage().getString():code==0?"Unbound":InputConstants.Type.KEYBOARD.getOrCreate(code).getDisplayName().getString();
  add(id>=8?15:id==2?0:id==7?7:4,name,listening==id?(notice.isEmpty()?"Esc cancels. Backspace clears.":notice):hint,listening==id?"Press a key":key,()->{listening=id;notice="";});
 }
 long confirmReset;
 int updates;
 @Override public void tick(){
  super.tick();
  if(searching||editing>=0||!flash.isEmpty())paint=true;
  if(System.nanoTime()>flashUntil)flash="";
  if((tab==11||tab==6||tab==16||flat())&&++updates%10==0)dirty=true;
 }
 void kuudra(){
  add(6,"Runs","Kuudra runs started this session",Tracker.runs(),()->{});
  add(6,"Runs restarted","New attempt after an unfinished run",Tracker.restarts(),()->{});
  add(6,"Runs failed","Runs ending in DEFEAT",Tracker.failures(),()->{});
  add(6,"Party !deathcount","Reply to !deathcount in Hypixel party chat",Tracker.party,()->Tracker.party=!Tracker.party);
  add(6,"Reset session","Clear run and death totals",confirmReset>System.nanoTime()?"Confirm reset":"Reset",()->{
   long now=System.nanoTime();if(confirmReset>now){Tracker.reset();confirmReset=0;}else confirmReset=now+3000000000L;
  });
  add(6,"Waypoints","Highlight saved blocks in Kuudra",nic.kuudra.Waypoints.enabled(),nic.kuudra.Waypoints::toggle);
  add(6,"Manage waypoints","Add, edit, delete or preview  /  "+nic.kuudra.Waypoints.size()+" saved","Open",()->nic.kuudra.Waypoints.manage(this));
 }
 void color(int page,Palette target){
  add(page,target.label+" color","Open color wheel or enter a hex code",target.hex(),()->target.open(this));
 }
 String sliding;
 boolean slider(String name){
  return switch(name){
   case "Heal below","Block duration","Clicks per second","First click delay","Random delay","Roster scale","Panel opacity","Row limit","Refresh interval","Minimum crowns","Health threshold","Pickup volume","Snowtris volume","ARR","DAS","DCD","SDF"->true;
   default->false;
  };
 }
 int min(String name){return switch(name){case "SDF"->1;case "Block duration"->50;case "Heal below","Health threshold"->1;case "Clicks per second"->1;case "First click delay"->0;case "Random delay"->0;case "Roster scale"->25;case "Panel opacity"->0;case "Row limit"->1;case "Refresh interval"->2;default->0;};}
 int max(String name){
  return switch(name){case "ARR"->50;case "DAS"->300;case "DCD"->200;case "SDF"->41;case "Block duration"->2000;case "Heal below"->100;case "Clicks per second"->20;case "First click delay"->500;case "Random delay"->500;case "Roster scale"->300;case "Panel opacity"->100;case "Row limit"->21;case "Refresh interval"->20;case "Minimum crowns","Pickup volume","Snowtris volume"->100;case "Health threshold"->Alerts.maximum();default->128;};
 }
 int current(String name){
  return switch(name){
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
  if(Set.of("Roster scale","Panel opacity","Row limit","Refresh interval").contains(name))Roster.dirty=true;
  int n=Math.clamp(value,min(name),max(name));
  switch(name){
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
  add(15,"Preview & position","Drag, snap and resize a sample roster","Edit",()->minecraft.gui.setScreen(new Layout(this,true)));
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
   add(11,"Pickup volume","Drag or scroll to adjust",Pickup.volume+"%",()->{});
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
   add(11,"Health threshold","Drag or scroll to adjust",Math.min(Alerts.hp,Alerts.maximum())+" HP",()->{});
   add(11,"Alert title",Alerts.title,"Edit",()->edit(3));
   color(11,Palette.ALERT);
   add(11,"Alert sound","Play a sound with the title",Alerts.sound,()->Alerts.sound=!Alerts.sound);
   add(11,"Sound choice","Click to cycle vanilla sounds",Alerts.tones[Alerts.tone],()->Alerts.tone=(Alerts.tone+1)%Alerts.tones.length);
  });
 }
 void collect(){
  if(!dirty)return;
  dirty=false;rows.clear();
  var k=KastSize.getConfig();
  ravengard();
  add(1,"Stretch view","Change the camera aspect ratio",k.enabled,()->k.enabled=!k.enabled);
  add(1,"Aspect preset","Click to cycle standard ratios",k.useCustomAspect?"Custom":k.getPresetEnum().getDisplayName(),()->{
   var a=AspectPreset.values();k.setPreset(a[(k.getPresetEnum().ordinal()+1)%a.length]);k.useCustomAspect=false;});
  add(1,"Custom ratio","Use the slider below",k.useCustomAspect,()->k.useCustomAspect=!k.useCustomAspect);
  add(1,"Aspect slider","Drag to set 1.00 to 3.00",String.format(Locale.ROOT,"%.2f",k.customAspect),()->{});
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
  add(2,"Ping","Server-reported latency in ms",ping,()->ping=!ping);
  add(2,"Server TPS","Estimated from world time updates",tps,()->tps=!tps);
  add(2,"Restart timer","Start a new split","Reset",()->Client.start=System.nanoTime());
  add(3,"Christmas","Pine, cranberry and warm gold",theme==4,()->theme=theme==4?0:4);
  add(3,"Theme","Cycle palettes",themes[theme],()->theme=(theme+1)%themes.length);
  add(8,"Right-click to copy","Copy a whole message from open chat",copyChat,()->copyChat=!copyChat);
  add(8,"Copy confirmation","Show a brief message after copying",copyFeedback,()->copyFeedback=!copyFeedback);
  bind(1,"Open NIC","Always available with /nic",menuKey);
  bind(3,"KastSize menu","Standalone aspect controls",0);
  for(int i=0;i<3;i++){
   final int n=i;
   String value=ChatKeys.messages[i];
   String show=value.isBlank()?"Click to enter a command or message":value;
   add(4,"Message "+(i+1),show,"Edit",()->edit(n));
   bind(4+i,"Shortcut "+(i+1),"Sends message "+(i+1)+" in game",ChatKeys.keys[i]);
  }
  bind(7,"Hold to zoom","Press a key to assign it",Zoom.key);
  add(7,"Magnification","Starting zoom on each press",Zoom.base+"x",()->Zoom.base=Zoom.base==16?2:Zoom.base*2);
  add(7,"Scroll to adjust","Use the wheel while zoomed",Zoom.scroll,()->Zoom.scroll=!Zoom.scroll);
  add(7,"Smooth transition","Ease in and out of zoom",Zoom.smooth,()->Zoom.smooth=!Zoom.smooth);
  add(7,"Scale sensitivity","Reduce mouse movement as you zoom",Zoom.slow,()->Zoom.slow=!Zoom.slow);
  if(tab==6||flat())kuudra();
  clampScroll();
 }
 double height(Row r){return slider(r.title)||r.title.equals("Aspect slider")?62:48;}
 double panelX(){return Extras.previews?SIDE+PIC:SIDE;}
 double panelW(){return Hd.W-panelX();}
 static final int LIST=TOP+56,LISTH=Hd.H-LIST;
 double total(){double sum=0;for(Row r:rows)sum+=height(r);return sum+12;}
 void clampScroll(){scroll=Math.clamp(scroll,0,Math.max(0,total()-LISTH));}
 static double sideY(int i){
  double y=TOP+8;
  for(int j=0;j<=i;j++)for(int h:headings)if(h==j)y+=24;
  return y+i*28.2;
 }
 boolean hit(double x,double y,double w,double h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
 void at(double x,double y){
  var window=minecraft==null?null:minecraft.getWindow();
  if(window==null)return;
  int w=window.getWidth(),h=window.getHeight();
  double was=scale;
  scale=Math.max(.3,Math.min((w-8)/(double)Hd.W,(h-8)/(double)Hd.H));
  if(scale!=was)dirty=true;
  left=(int)((w-Hd.W*scale)/2);top=(int)((h-Hd.H*scale)/2);
  mx=(x*window.getGuiScale()-left)/scale;my=(y*window.getGuiScale()-top)/scale;
 }
 /** Which thing the mouse is on, so the picture is only drawn again when that changes. */
 int under(){
  for(int i=0;i<order.length;i++)if(hit(0,sideY(i),SIDE,28))return 1+i;
  if(my<TOP)return mx>Hd.W-TOP?50:mx>Hd.W-368?51:mx>Hd.W-408?52:0;
  if(!wide()&&my>=LIST){double y=LIST-scroll;for(int i=0;i<rows.size();i++){double h=height(rows.get(i));if(hit(panelX(),y,panelW(),h))return 100+i*4+(mx>Hd.W-170?1:0);y+=h;}}
  for(int i=0;i<spots.size();i++){Spot s=spots.get(i);if(mx<panelX()&&hit(s.x,s.y,s.w,s.h))return 1000+i;}
  return hit(Hd.W-130,TOP,130,56)?53:0;
 }
 boolean wide(){return tab==FINDER&&!flat();}
 public void extractRenderState(GuiGraphicsExtractor g,int x,int y,float dt){
  at(x,y);
  boolean fresh=dirty;
  collect();
  int now=under();
  if(fresh||paint||now!=hovered||wide()||sliding!=null||ratioDrag){hovered=now;paint=false;draw(fresh);}
  g.fill(0,0,width,height,0xA0040608);
  view.show(g,left,top);
  if(now>=100&&now<1000){Row r=rows.get((now-100)/4);if(cut(r))g.setTooltipForNextFrame(font.split(Component.literal(r.hint),260),x,y);}
 }
 double hintWidth(Row r){return panelW()-48-(r.child?22:0)-(r.header!=null?20:0)-controlWidth(r);}
 boolean cut(Row r){return Hd.width(r.hint,12.5,false)>hintWidth(r);}
 double controlWidth(Row r){return slider(r.title)||r.title.equals("Aspect slider")?70:r.value.equals("true")||r.value.equals("false")?40:r.value.isBlank()?0:Math.min(210,Hd.width(r.value,13,true)+(swatch(r)?62:40));}
 static boolean swatch(Row r){return r.title.endsWith(" color")&&r.value.matches("#[0-9A-F]{6}");}
 void draw(boolean fresh){
  Hd.Theme t=Hd.theme();Hd h=view;
  h.begin(Hd.W,Hd.H,scale);
  h.rect(0,0,Hd.W,Hd.H,t.page());
  if(wide()){
   h.g.translate(SIDE,TOP);
   Finder.draw(h,Hd.W-SIDE,Hd.H-TOP,mx-SIDE,my-TOP);
   h.g.translate(-SIDE,-TOP);
  }else{
   if(Extras.previews)preview(h,fresh);
   list(h,t);
  }
  h.rect(0,TOP,SIDE,Hd.H-TOP,t.side());h.rect(SIDE-1,TOP,1,Hd.H-TOP,t.line());
  for(int i=0;i<order.length;i++){
   double y=sideY(i);
   for(int j=0;j<headings.length;j++)if(headings[j]==i)h.text(headingNames[j],16,y-17,11.5,false,t.muted());
   boolean on=order[i]==tab&&!flat(),hot=hit(0,y,SIDE,28);
   if(on||hot)h.rect(0,y,SIDE-1,28,on?t.accent():t.hover());
   int ink=on?t.onAccent():t.text();
   Icons.draw(h,order[i],16,y+7,14,ink);
   h.text(category(order[i]),42,y+6.5,14,on,ink);
  }
  h.rect(0,0,Hd.W,TOP,t.bar());h.rect(0,TOP-1,Hd.W,1,t.line());
  h.text("NECRONISCOOL NIC",16,15,16,true,t.accent());
  h.text("4.5.0",26+Hd.width("NECRONISCOOL NIC",16,true),18,12.5,false,saveError?0xffff6b6b:t.muted());
  if(saveError)h.text("Settings could not be saved",250,18,12.5,true,0xffff6b6b);
  double sx=Hd.W-TOP-320;
  h.rect(sx,0,1,TOP-1,t.line());h.rect(Hd.W-TOP,0,1,TOP-1,t.line());
  if(searching||hit(sx,0,320,TOP))h.rect(sx+1,0,319,TOP-1,t.hover());
  if(searching)h.rect(sx+1,TOP-3,319,2,t.accent());
  h.stroke(new java.awt.geom.Ellipse2D.Double(sx+16,16,11,11),2,t.accent());h.line(sx+25.5,25.5,sx+31,31,2.4,t.accent());
  if(search!=null&&(searching||!search.getValue().isEmpty()))typed(h,search,sx+44,15,230,14.5,searching,t);
  else h.text("Search settings",sx+44,15,14.5,false,t.muted());
  if(flat()){cross(h,sx+298,24,5,t.text());}else if(!searching)h.right("Ctrl F",sx+308,17,12,false,t.muted());
  boolean close=hit(Hd.W-TOP,0,TOP,TOP);
  if(close)h.rect(Hd.W-TOP+1,0,TOP-1,TOP-1,t.hover());
  cross(h,Hd.W-TOP/2.0,24,6,close?t.accent():t.text());
  h.end();
 }
 static void cross(Hd h,double x,double y,double r,int c){h.line(x-r,y-r,x+r,y+r,2,c);h.line(x+r,y-r,x-r,y+r,2,c);}
 void preview(Hd h,boolean fresh){
  if(fresh||picture.image==null||tab==11){
   spots.clear();
   picture.begin(PIC,Hd.H-TOP,scale);
   picture.g.clipRect(0,0,PIC,Hd.H-TOP);
   try{
    Hot hot=(title,x,y,w,height)->spots.add(new Spot(title,x+SIDE,y+TOP,w,height));
    if(Set.of(0,17,16,10,9,11,20).contains(tab))SceneA.draw(picture,tab,hot);else SceneB.draw(picture,tab,hot);
   }catch(RuntimeException|LinkageError e){org.slf4j.LoggerFactory.getLogger("NIC").warn("Preview of page {} failed",tab,e);}
   picture.end();
  }
  var at=new java.awt.geom.AffineTransform();at.translate(SIDE,TOP);at.scale(1/scale,1/scale);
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
  h.text(flat()?rows.size()+(rows.size()==1?" result":" results"):category(tab),x+20,TOP+16,21,true,t.text());
  boolean groups=!flat()&&rows.stream().anyMatch(r->r.header!=null);
  if(groups)h.right(pageExpanded()?"Collapse all":"Expand all",Hd.W-22,TOP+22,12.5,false,hit(Hd.W-130,TOP,130,56)?t.accent():t.muted());
  h.rect(x+20,LIST-1,w-40,1,t.line());
  if(rows.isEmpty())h.text("Nothing found. Try another word.",x+20,LIST+16,14,false,t.muted());
  var clip=h.g.getClip();h.g.clip(new java.awt.geom.Rectangle2D.Double(x,LIST,w,LISTH));
  double y=LIST-scroll;
  for(Row r:rows){
   double height=height(r);
   if(y+height>LIST&&y<Hd.H)row(h,t,r,x,y,w,height);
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
  boolean locked=materialLocked(r),hot=my>=LIST&&hit(x,y,w-10,height),lit=r.title.equals(flash)&&System.nanoTime()<flashUntil;
  double tx=x+20+(r.child?22:0),end=x+w-24;
  if(lit)h.rect(x+8,y,w-18,height-1,t.accent()&0xffffff|0x40000000);
  else if(hot&&!locked)h.rect(x+8,y,w-18,height-1,t.hover());
  h.rect(x+20,y+height-1,w-40,1,t.line());
  if(r.child)h.rect(x+26,y,1.5,height-1,t.line());
  if(r.header!=null){
   double cx=tx+4,cy=y+17;boolean open=expanded.contains(r.header.name);
   h.stroke(open?Hd.path(false,cx-4,cy-2,cx,cy+2,cx+4,cy-2):Hd.path(false,cx-2,cy-4,cx+2,cy,cx-2,cy+4),2,t.accent());
   tx+=20;
  }
  int ink=locked?t.muted():t.text();
  h.text(r.title,tx,r.hint.isBlank()?y+15:y+8,14.5,true,ink);
  if(flat()&&!slider(r.title)){
   String where=Hd.fit(r.location,end-controlWidth(r)-tx-Hd.width(r.title,14.5,true)-24,11.5,false);
   h.text(where,tx+Hd.width(r.title,14.5,true)+10,y+10.5,11.5,false,t.accent());
  }
  if(editingRow(r)){
   h.rect(tx-6,y+25,end-tx-70,19,t.side());h.frame(tx-6,y+25,end-tx-70,19,1,t.accent());
   typed(h,editor,tx,y+27.5,end-tx-84,13,true,t);
   h.right("Enter saves",end,y+28,12,false,t.accent());
   return;
  }
  h.text(Hd.fit(r.hint,hintWidth(r),12.5,false),tx,y+27,12.5,false,t.muted());
  boolean aspect=r.title.equals("Aspect slider");
  if(slider(r.title)||aspect){
   h.right(r.value,end,y+9,14,true,t.accent());
   double from=tx,wide=end-tx,part=aspect?(KastSize.getConfig().customAspect-1)/2:(current(r.title)-min(r.title))/(double)Math.max(1,max(r.title)-min(r.title));
   h.rect(from,y+50,wide,4,t.line());h.rect(from,y+50,wide*part,4,t.accent());
   h.rect(from+(wide-8)*part,y+44.5,8,15,t.text());
  }else if(r.value.equals("true")||r.value.equals("false")){
   boolean on=r.value.equals("true");
   h.rect(end-22,y+13,22,22,on?t.accent():t.side());
   h.frame(end-22,y+13,22,22,1.5,on?t.accent():t.muted());
   if(on)h.stroke(Hd.path(false,end-17,y+24,end-12.5,y+28.5,end-5,y+19),2.6,t.onAccent());
  }else if(!r.value.isBlank()){
   String value=Hd.fit(r.value,170,13,true);
   double size=Hd.width(value,13,true);
   if(INFO.contains(r.title)||r.title.equals("Ravengard Plus")&&Loot.available){h.right(value,end,y+16,14,true,t.accent());return;}
   double full=size+(swatch(r)?46:24);
   h.rect(end-full,y+10,full,28,hot&&!locked?t.line():t.side());h.frame(end-full,y+10,full,28,1,hot&&!locked?t.accent():t.line());
   if(swatch(r))h.rect(end-full+9,y+17,14,14,0xff000000|Integer.parseInt(r.value.substring(1),16));
   h.right(value,end-12,y+16.5,13,true,locked?t.muted():t.accent());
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
  if(wide()&&mx>=SIDE&&my>=TOP)return Finder.click(mx-SIDE,my-TOP,e.button());
  if(!leftButton)return false;
  if(my<TOP){
   if(mx>=Hd.W-TOP){onClose();return true;}
   if(mx>=Hd.W-TOP-320){
    if(flat()&&mx>=Hd.W-TOP-40)search.setValue("");
    searching=true;setFocused(search);search.setFocused(true);search.moveCursorToEnd(false);
   }
   return true;
  }
  for(int i=0;i<order.length;i++)if(hit(0,sideY(i),SIDE,28)){navigate(order[i]);return true;}
  if(mx<panelX()){
   for(int i=spots.size()-1;i>=0;i--){Spot s=spots.get(i);if(hit(s.x,s.y,s.w,s.h)){jump(s.title);return true;}}
   return true;
  }
  if(!flat()&&hit(Hd.W-130,TOP,130,56)){expandPage();return true;}
  if(my<LIST)return true;
  if(total()>LISTH&&mx>=Hd.W-12){
   scrollDragging=true;grab=my>=thumbTop()&&my<thumbTop()+thumbSize()?my-thumbTop():thumbSize()/2;
   scrollToMouse();return true;
  }
  double y=LIST-scroll;
  for(Row r:rows){
   double height=height(r);
   if(my>=y&&my<y+height){press(r,y);return true;}
   y+=height;
  }
  return true;
 }
 void press(Row r,double y){
  double tx=panelX()+20+(r.child?22:0),end=Hd.W-24;
  if(r.header!=null&&(r.run==null||mx<end-40)){
   if(!expanded.add(r.header.name))expanded.remove(r.header.name);
   return;
  }
  if(flat()&&!slider(r.title)&&my<y+24&&mx>tx+Hd.width(r.title,14.5,true)&&mx<end-controlWidth(r)-14){reveal(r);return;}
  if(materialLocked(r))return;
  sliderFrom=tx;sliderWidth=end-tx;
  if(slider(r.title)){if(my>=y+36){sliding=r.title;slide();}return;}
  if(r.title.equals("Aspect slider")){if(my>=y+36){ratioDrag=true;ratio();}return;}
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
  if(wide()){Finder.scroll(mx-SIDE,my-TOP,dy);return true;}
  collect();
  double at=LIST-scroll;
  if(my>=LIST&&mx>=panelX())for(Row r:rows){
   double height=height(r);
   // Only on the bar itself, so scrolling the list doesn't change settings on the way
   if(slider(r.title)&&my>=at+42&&my<at+height){updateSlider(r.title,current(r.title)+(int)Math.signum(dy));Roster.save();Prefs.save();return true;}
   at+=height;
  }
  scroll-=dy*48;clampScroll();paint=true;return true;
 }
 public boolean charTyped(CharacterEvent e){
  dirty=true;
  if(editing>=0)return editor.charTyped(e);
  if(searching)return search.charTyped(e);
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
   if(k!=0&&listening>=4&&listening<=6&&ChatKeys.messages[listening-4].isBlank()){notice="Enter a message first.";return true;}
   if(k!=0&&((listening!=8&&k==rosterKey)||(listening!=9&&k==rosterMenu)||(listening!=7&&k==Zoom.key)||duplicate(k)||(listening!=1&&k==menuKey)||(listening!=2&&k==espKey)||(listening!=3&&KastSizeClient.menuKey().matches(e)))){
    notice="Already assigned. Choose another.";return true;
   }
   if(listening==1)menuKey=k;
   else if(listening==2)espKey=k;
   else if(listening==8)rosterKey=k;
   else if(listening==9)rosterMenu=k;
   else if(listening==7)Zoom.key=k;
   else if(listening>=4)ChatKeys.keys[listening-4]=k;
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
  if(e.key()==InputConstants.KEY_ESCAPE){onClose();return true;}
  return super.keyPressed(e);
 }
 public void removed(){view.close();picture.close();Roster.save();cancelEdit();Prefs.save();KastSize.saveConfig();super.removed();}
}
