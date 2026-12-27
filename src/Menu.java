package snowrain.ui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import com.kast1ent.kastsize.*;
import com.kast1ent.kastsize.client.KastSizeClient;
import java.util.*;
import nic.kuudra.Tracker;
import static snowrain.ui.Prefs.*;

public final class Menu extends Screen {
 record Section(String name,Runnable children){}
 record Row(int tab,String title,String hint,String value,Runnable run,Section header,boolean child,String location){}
 final Set<String> expanded=new HashSet<>();
 boolean inSection;
 int childPage=-1;
 List<Row> rows=new ArrayList<>();
 String[] tabs={"Ravengard","KastSize","HUD","Style","Controls","Commands","Kuudra","Zoom","Chat"};
 static final int[] order={0,6,2,3,7,1,8,5,4};
 static final int[] sideY={60,82,122,144,166,188,228,250,272};
 static final int[] pane={0,9,10,11,12,15,16,17};
 int tab,scroll,drag=-1;
 static final String[] kuudraPages={"Death Tracker","Waypoints"};
 static final int[] kuudraPanes={6,14};
 int kuudraPage;
 final int[] positions=new int[18];
 int page(){return tab==0?pane[section]:tab==6?kuudraPanes[kuudraPage]:tab;}
 String category(int id){
  return switch(id){
   case 15,16,17->"Ravengard / "+pages[id-10];
   case 0,9,10,11,12->"Ravengard / "+pages[id==0?0:id-8];
   case 6,14->"Kuudra / "+kuudraPages[id==6?0:1];
   default->tabs[id];
  };
 }
 void navigate(int destination){
  if(!flat())positions[page()]=scroll;
  tab=destination;
  for(int i=0;i<pane.length;i++)if(pane[i]==destination){tab=0;section=i;}
  for(int i=0;i<kuudraPanes.length;i++)if(kuudraPanes[i]==destination){tab=6;kuudraPage=i;}
  search.setValue("");scroll=positions[page()];dirty=true;
 }
 void reveal(Row result){
  String prefix=category(result.tab)+" / ";
  if(result.location.startsWith(prefix))expanded.add(result.location.substring(prefix.length()));
  navigate(result.tab);collect();
  for(int i=0;i<rows.size();i++)if(rows.get(i).title.equals(result.title)){
   scroll=Math.clamp(i-1,0,Math.max(0,rows.size()-6));break;
  }
 }
 int pathRight(Row r){return slider(r.title)?382:412;}
 String pathLabel(Row r){
  int space=pathRight(r)-144-font.width(r.title);
  if(space<38)return "";
  String path=font.width(r.location)<=space?r.location:category(r.tab);
  return font.plainSubstrByWidth(path,space);
 }
 boolean overPath(Row r,int y){
  if(!flat())return false;
  int width=font.width(pathLabel(r));
  return width>0&&hit(pathRight(r)-width-3,y+1,width+6,13);
 }
 boolean searching,scrollDragging;
 int thumbOffset;
 String groupName="";
 boolean flat(){return !query.isEmpty();}
 String query="";
 final int white=0xfffaf5ff,muted=0xffb3a5c4;
 int mx,my;
 double scale;
 GuiGraphicsExtractor g;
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
 void arrow(int x,int y,boolean open,int color){
  for(int i=0;i<5;i++){
   if(open)g.fill(x-4+i,y-2+i,x+5-i,y-1+i,color);
   else g.fill(x-2+i,y-4+i,x-1+i,y+5-i,color);
  }
 }
 int listening,section,editing=-1;
 boolean dirty=true;
 static final String[] pages={"ESP","Chests","Loot","Alerts","Misc","Roster","Combat","Map"};
 static final int[] edges={124,151,192,223,262,292,333,376,401};
 int tabX(int i){return tab==0?edges[i]:124+i*88;}
 int tabWidth(int i){return tabX(i+1)-tabX(i)-2;}
 static final String[] themes={"Orchid","Glacier","Iris","Mint","Christmas"};
 EditBox search,editor;
 protected void init(){
  dirty=true;searching=false;
  editing=-1;
  editor=addWidget(new EditBox(font,144,0,215,12,Component.literal("Edit text")));
  editor.setBordered(false);editor.setEditable(true);editor.visible=false;
  search=addWidget(new EditBox(font,241,16,148,12,Component.literal("Search settings")));
  search.setBordered(false);search.setMaxLength(64);search.setValue(query);
  search.setResponder(v->{
   if(query.isEmpty()&&!v.isBlank())positions[page()]=scroll;
   query=v.strip();scroll=query.isEmpty()?positions[page()]:0;dirty=true;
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
  editor.visible=true;
  editor.setMaxLength(id==4?32:id==3?64:256);
  editor.setValue(id==4?Pickup.title:id==3?Alerts.title:ChatKeys.messages[id]);
  setFocused(editor);editor.setFocused(true);
  editor.moveCursorToEnd(false);editor.setHighlightPos(0);
 }
 void cancelEdit(){
  if(editing<0)return;
  editing=-1;editor.visible=false;editor.setFocused(false);setFocused(null);dirty=true;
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
  add(id>=8?15:id==2?0:id==7?7:id>=4?5:4,name,listening==id?(notice.isEmpty()?"Esc cancels. Backspace clears.":notice):hint,listening==id?"Press a key":font.plainSubstrByWidth(key,91),()->{listening=id;notice="";});
 }
 long confirmReset;
 int updates;
 @Override public void tick(){
  super.tick();
  if(((tab==0&&pane[section]==11)||tab==6||flat())&&++updates%10==0)dirty=true;
 }
 void kuudra(){
  add(6,"Runs","Kuudra runs started this session",Tracker.runs(),()->{});
  add(6,"Runs restarted","New attempt after an unfinished run",Tracker.restarts(),()->{});
  add(6,"Runs failed","Runs ending in DEFEAT",Tracker.failures(),()->{});
  add(6,"Party !deathcount","Reply to !deathcount in Hypixel party chat",Tracker.party,()->Tracker.party=!Tracker.party);
  add(6,"Reset session","Clear run and death totals",confirmReset>System.nanoTime()?"Confirm reset":"Reset",()->{
   long now=System.nanoTime();if(confirmReset>now){Tracker.reset();confirmReset=0;}else confirmReset=now+3000000000L;
  });
  add(14,"Waypoints","Highlight saved blocks in Kuudra",nic.kuudra.Waypoints.enabled(),nic.kuudra.Waypoints::toggle);
  add(14,"Manage waypoints","Add, edit, delete or preview  /  "+nic.kuudra.Waypoints.size()+" saved","Open",()->nic.kuudra.Waypoints.manage(this));
 }
 void color(int page,Palette target){
  add(page,target.label+" color","Open color wheel or enter a hex code",target.hex(),()->target.open(this));
 }
 String sliding;
 boolean slider(String name){
  return switch(name){
   case "Heal below","Block duration","Portal range","Clicks per second","First click delay","Random delay","Roster scale","Panel opacity","Row limit","Nearby distance","Refresh interval","Player range","Chest range","Corpse range","Loot range","Minimum crowns","Health threshold","Pickup volume","Flux volume","ARR","DAS","DCD","SDF"->true;
   default->false;
  };
 }
 int min(String name){return switch(name){case "SDF"->1;case "Block duration"->50;case "Heal below","Health threshold"->1;case "Portal range"->0;case "Clicks per second"->1;case "First click delay"->0;case "Random delay"->0;case "Roster scale"->25;case "Panel opacity"->0;case "Row limit"->1;case "Nearby distance"->1;case "Refresh interval"->2;default->0;};}
 int max(String name){
  return switch(name){case "ARR"->50;case "DAS"->300;case "DCD"->200;case "SDF"->41;case "Block duration"->2000;case "Heal below"->100;case "Portal range"->128;case "Clicks per second"->20;case "First click delay"->500;case "Random delay"->500;case "Roster scale"->300;case "Panel opacity"->100;case "Row limit"->21;case "Nearby distance"->128;case "Refresh interval"->20;case "Minimum crowns","Pickup volume","Flux volume"->100;case "Health threshold"->Alerts.maximum();default->128;};
 }
 int current(String name){
  return switch(name){
   case "Heal below"->Combat.threshold;
   case "Block duration"->Combat.duration;
   case "Portal range"->portalRange;
   case "Clicks per second"->Loot.cps;
   case "First click delay"->Loot.firstDelay;
   case "Random delay"->Loot.randomDelay;
   case "Roster scale"->Math.round(Roster.cfg.scale*100);
   case "Panel opacity"->Roster.cfg.backgroundOpacity;
   case "Row limit"->Roster.cfg.maxRows;
   case "Nearby distance"->Roster.cfg.nearbyRange;
   case "Refresh interval"->Roster.cfg.refreshTicks;
   case "Minimum crowns"->Loot.minimum;
   case "ARR"->Handling.arr;
   case "DAS"->Handling.das;
   case "DCD"->Handling.dcd;
   case "SDF"->Handling.sdf;
   case "Flux volume"->fluxVolume;
   case "Pickup volume"->Pickup.volume;
   case "Player range"->range;
   case "Corpse range"->corpseRange;
   case "Chest range"->Chests.radius;
   case "Loot range"->lootRange;
   default->Math.min(Alerts.hp,Alerts.maximum());
  };
 }
 void updateSlider(String name,int value){
  if(Set.of("Roster scale","Panel opacity","Row limit","Nearby distance","Refresh interval").contains(name))Roster.dirty=true;
  int n=Math.clamp(value,min(name),max(name));
  switch(name){
   case "Heal below"->Combat.threshold=n;
   case "Block duration"->Combat.duration=n;
   case "Portal range"->portalRange=n;
   case "Clicks per second"->Loot.cps=n;
   case "First click delay"->Loot.firstDelay=n;
   case "Random delay"->Loot.randomDelay=n;
   case "Roster scale"->Roster.cfg.scale=n/100f;
   case "Panel opacity"->Roster.cfg.backgroundOpacity=n;
   case "Row limit"->Roster.cfg.maxRows=n;
   case "Nearby distance"->Roster.cfg.nearbyRange=n;
   case "Refresh interval"->Roster.cfg.refreshTicks=n;
   case "Minimum crowns"->Loot.minimum=n;
   case "ARR"->Handling.arr=n;
   case "DAS"->Handling.das=n;
   case "DCD"->Handling.dcd=n;
   case "SDF"->Handling.sdf=n;
   case "Flux volume"->fluxVolume=n;
   case "Pickup volume"->Pickup.volume=n;
   case "Player range"->range=n;
   case "Corpse range"->corpseRange=n;
   case "Chest range"->Chests.radius=n;
   case "Loot range"->lootRange=n;
   case "Health threshold"->Alerts.hp=n;
  }
  dirty=true;
 }
 void distanceRow(int page,String name){
  add(page,name,"0 disables. Drag or scroll",current(name)+" blocks",()->{});
 }
 void slide(){updateSlider(sliding,min(sliding)+(int)Math.round((mx-289)*(max(sliding)-min(sliding))/165d));}
 static final int[][] icons={
  {56,254,130,146,146,84,56,16},{68,254,146,254,124,84,84,68},
  {255,129,129,129,255,24,60,0},{24,60,126,255,126,60,24,0},
  {120,132,132,132,122,5,2,1},{255,129,165,165,129,255,0,0},
  {255,129,189,129,255,32,64,0},{64,32,16,32,78,0,0,0},{255,129,213,129,189,129,255,0}};
 void icon(int i,int x,int y,int c){
  for(int j=0;j<8;j++)for(int k=0;k<8;k++)if((icons[i][j]&(128>>k))!=0)g.fill(x+k,y+j,x+k+1,y+j+1,c);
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
   add(15,"Nearby only","Limit to loaded players in range",c.nearbyOnly,()->c.nearbyOnly=!c.nearbyOnly);
   add(15,"Nearby distance","Applies with Nearby only",c.nearbyRange+" blocks",()->{});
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
   distanceRow(0,"Player range");
   bind(2,"Toggle ESP","Key for player and corpse outlines",espKey);
   add(0,"Living players","Outline living players",alive,()->alive=!alive);
   add(0,"Invisible players","Include hidden players",invisible,()->invisible=!invisible);
   add(0,"Teammates","Include scoreboard allies",allies,()->allies=!allies);
   color(0,Palette.ALIVE);color(0,Palette.TEAM);
  });
  group(0,"Corpse ESP","Corpses",enabled?"Outline bodies":"Requires Player ESP",dead,()->dead=!dead,()->{
   distanceRow(0,"Corpse range");
   color(0,Palette.CORPSE);
  });
  group(0,"Chest ESP","Chest ESP","Highlights through walls",Chests.enabled,()->Chests.enabled=!Chests.enabled,()->{
   distanceRow(0,"Chest range");
   color(0,Palette.CHEST);
  });
  group(0,"Floor loot ESP","Floor loot ESP","Highlights on floor and wall items",floorLoot,()->floorLoot=!floorLoot,()->{
   distanceRow(0,"Loot range");
   add(0,"Show marker icon","Floor loot diamond only. Keep the outline.",floorMarker,()->floorMarker=!floorMarker);
   color(0,Palette.FLOOR);
  });
  group(0,"Escape portal ESP","Escape portal ESP","Highlight exit portals through walls",portals,()->portals=!portals,()->{
   distanceRow(0,"Portal range");color(0,Palette.PORTAL);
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
  add(12,"Target health","Name, HP, bar, colors and position   /thp","Settings",()->minecraft.gui.setScreen(dev.targethealth.client.TargetHealthFeature.configScreen(this)));
  add(12,"Last hit damage","Estimated HP lost below the target bar",LastHit.enabled,()->LastHit.enabled=!LastHit.enabled);
  add(12,"Align hotbar and bars","Align health, stamina and item slots",align,()->align=!align);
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
  add(2,"Flux Sprint","Falling blocks  /  40-line sprint","Play",()->minecraft.gui.setScreen(new Flux(this)));
  add(2,"Flux volume","Flux Sprint effects only. Set to 0 for silence.",fluxVolume+"%",()->{});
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
   add(5,"Message "+(i+1),show,"Edit",()->edit(n));
   bind(4+i,"Shortcut "+(i+1),"Sends message "+(i+1)+" in game",ChatKeys.keys[i]);
  }
  bind(7,"Hold to zoom","Press a key to assign it",Zoom.key);
  add(7,"Magnification","Starting zoom on each press",Zoom.base+"x",()->Zoom.base=Zoom.base==16?2:Zoom.base*2);
  add(7,"Scroll to adjust","Use the wheel while zoomed",Zoom.scroll,()->Zoom.scroll=!Zoom.scroll);
  add(7,"Smooth transition","Ease in and out of zoom",Zoom.smooth,()->Zoom.smooth=!Zoom.smooth);
  add(7,"Scale sensitivity","Reduce mouse movement as you zoom",Zoom.slow,()->Zoom.slow=!Zoom.slow);
  if(tab==6||flat())kuudra();
  scroll=Math.max(0,Math.min(scroll,rows.size()-6));
 }
 boolean hit(int x,int y,int w,int h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
 void box(int x,int y,int w,int h,int c){
  g.fill(x+2,y,x+w-2,y+h,c);g.fill(x,y+2,x+2,y+h-2,c);g.fill(x+w-2,y+2,x+w,y+h-2,c);
 }
 void text(String s,int x,int y,int c){g.text(font,s,x,y,c,false);}
 void at(double x,double y){
  scale=Math.min(1.25,Math.min((width-8)/480d,(height-8)/304d));
  scale=Math.max(.1,scale);mx=(int)((x-width*.5)/scale+240);my=(int)((y-height*.5)/scale+152);
 }
 public void extractRenderState(GuiGraphicsExtractor graphics,int x,int y,float dt){
  at(x,y);collect();g=graphics;
  g.fill(0,0,width,height,0x99060410);
  var p=g.pose();p.pushMatrix();
  try{
   p.translate(width*.5f,height*.5f);p.scale((float)scale);p.translate(-240,-152);
   int a=accent();boolean holiday=theme==4;int muted=holiday?0xffb3d4ca:this.muted;
   box(-3,-3,486,310,0x66000000);box(-1,-1,482,306,holiday?0xff986546:0xff463252);
   box(0,0,480,304,holiday?0xff081d19:0xff100c19);box(0,0,480,40,holiday?0xff6a172b:0xff191224);
   if(holiday){
    g.fill(2,39,478,40,a);
    for(int i=0;i<5;i++){
     int xx=141+i*10,yy=8+(i%3)*3;
     g.fill(xx,0,xx+1,yy,0xffd69f6b);
     box(xx-2,yy,6,6,i%2==0?0xffffda8d:0xff8ad9ad);
    }
   }
   // Three heads, shoulders, ribs and a tapering spine.
   g.fill(10,18,31,20,a);g.fill(19,15,22,32,a);
   for(int i=0;i<3;i++){
    int xx=8+i*9,yy=i==1?7:11;
    g.fill(xx,yy,xx+7,yy+7,a);
    g.fill(xx+1,yy+3,xx+3,yy+4,0xff130f19);g.fill(xx+4,yy+3,xx+6,yy+4,0xff130f19);
    g.fill(14+i,21+i*3,27-i,23+i*3,a);
   }
   text("NECRONISCOOL",36,16,white);text("NIC",48+font.width("NECRONISCOOL"),16,a);
   box(232,8,180,24,searching?0xff443054:(holiday?0xff400f1b:0xff0e0a16));
   if(search.getValue().isEmpty()&&!searching){text("Search settings",241,16,muted);box(364,12,42,16,0x20ffffff);text("Ctrl F",369,16,white);}
   else search.extractRenderState(g,mx,my,dt);
   if(!search.getValue().isEmpty())text("x",398,16,white);
   box(417,9,22,22,0x19ffffff);box(447,9,22,22,0x19ffffff);text("*",426,17,hit(414,6,30,28)?a:white);text("x",455,15,hit(444,6,32,28)?a:white);
   g.fill(111,40,112,304,holiday?0xff23513f:0xff31253e);text("GAME MODES",13,48,muted);text("DISPLAY",13,108,muted);text("INPUT",13,214,muted);
   for(int i=0;i<tabs.length;i++){
    int y0=sideY[i];boolean active=order[i]==tab&&query.isEmpty();
    if(active||hit(7,y0,97,21))box(7,y0,97,21,active?0x38000000|(a&0xffffff):(holiday?0xff234539:0xff251b32));
    if(active)g.fill(7,y0+5,9,y0+16,a);
    icon(i,14,y0+6,active?a:muted);text(tabs[order[i]],29,y0+7,active?a:white);
   }
   box(188,11,35,18,0x35000000);text("4.4.0",193,16,a);
   String title=query.isEmpty()?tabs[tab].toUpperCase(Locale.ROOT):"RESULTS  "+rows.size();
   if((tab==0||tab==6)&&!flat()){
    String[] labels=tab==0?pages:kuudraPages;
    int selected=tab==0?section:kuudraPage;

    for(int i=0;i<labels.length;i++){
     int xx=tabX(i),step=tabWidth(i)+2;
     if(i==selected||hit(xx,47,step-2,19))box(xx,47,step-2,19,0x39000000|(a&0xffffff));
     if(i==selected)g.fill(xx+3,65,xx+step-5,66,a);text(labels[i],xx+(step-2-font.width(labels[i]))/2,53,i==selected?a:muted);
    }
   }else{
   box(124,48,font.width(title)+16,17,0x30000000|(a&0xffffff));text(title,132,53,a);}
   String footer=saveError?"Save failed":"ESC  Close";
   if(flat()&&!rows.isEmpty())text((scroll+1)+"-"+Math.min(scroll+6,rows.size())+" / "+rows.size(),294,53,muted);
   if(tab==0&&!flat()&&!saveError){
    String action=pageExpanded()?"Collapse":"Expand";
    box(401,47,63,19,hit(401,47,63,19)?0x48000000|(a&0xffffff):0x22000000|(a&0xffffff));
    text(action,433-font.width(action)/2,53,a);
   }else text(footer,461-font.width(footer),53,saveError?0xffff6666:muted);
   if(rows.isEmpty())text("No matching settings",132,88,muted);
   for(int i=0;i<6&&scroll+i<rows.size();i++){
    Row r=rows.get(scroll+i);int y0=72+i*37;
    boolean disabled=materialLocked(r);
    int left=r.child?132:124;
    box(left,y0,466-left,34,!disabled&&hit(left,y0,466-left,34)?(holiday?0xff245340:0xff30223e):(holiday?0xff12362d:0xff1d162a));
    if(r.child)g.fill(126,y0,127,y0+34,0x55000000|(a&0xffffff));
    if(editing<0&&!overPath(r,y0)&&hit(left,y0,466-left,34)){
     String tip=switch(r.title){
      case "Ravengard Plus"->Loot.available?r.hint:"Download from Modrinth. Minecraft will ask before opening the link.";
      case "Minimum crowns"->"Price per item. Scroll for steps of 1. Zero accepts any known price.";
      case "Health threshold"->"Warn below this HP. Scroll for steps of 1. Recover to rearm.";
      case "Alert title","Pickup text"->"Enter saves. Escape or clicking away cancels.";
      case "Take crafting materials"->"Items without a crown price use the crafting material filter.";
      case "Crafting material rarity"->disabled?"Enable Take crafting materials first.":"Minimum rarity for crafting materials only. Click to cycle.";
      default->r.hint;
     };
     if(r.tab==8||r.tab==14||r.title.equals("Ravengard Plus")||r.title.equals("Show marker icon")||r.header!=null||r.child||r.title.equals("Chest ESP")||r.tab==11||r.tab==9||r.title.equals("Rarity override")||r.title.equals("Override rarity")||slider(r.title)||r.title.endsWith(" color")||r.title.startsWith("Alert ")||r.title.equals("Health alert")||r.title.equals("Sound choice")||r.title.equals("Take crafting materials")||r.title.equals("Crafting material rarity"))
      g.setTooltipForNextFrame(Component.literal(tip),x,y);
    }
    int tx=left+10;
    if(r.header!=null){
     arrow(137,y0+16,expanded.contains(r.header.name),a);
     tx=150;
     text(r.header.name,tx,y0+5,white);
     if(!r.header.name.equals(r.title))text(r.title,415-font.width(r.title),y0+5,white);
    }else text(r.title,tx,y0+5,disabled?0xff929297:white);
    if(flat()){
     String where=pathLabel(r);
     boolean hovering=overPath(r,y0);
     text(where,pathRight(r)-font.width(where),y0+5,hovering?a:muted);
     if(hovering)g.setTooltipForNextFrame(Component.literal("Go to "+r.location),x,y);
    }
    if(editingRow(r)){
     editor.setX(tx);editor.setY(y0+19);
     g.fill(tx-2,y0+16,tx+218,y0+31,0x66000000);
     g.fill(tx-2,y0+30,tx+218,y0+31,a);
     editor.extractRenderState(g,mx,my,dt);
     text("Enter to save",453-font.width("Enter to save"),y0+13,a);
     continue;
    }
    text(font.plainSubstrByWidth(r.tab==2&&r.child?r.hint.split("  ",2)[0]:r.hint,slider(r.title)?283-tx:r.header!=null?264:218),tx,y0+19,muted);
    if(slider(r.title)){
     int end=289+Math.round(165f*(current(r.title)-min(r.title))/Math.max(1,max(r.title)-min(r.title)));
     text(r.value,453-font.width(r.value),y0+5,a);
     g.fill(289,y0+23,455,y0+26,0xff514263);g.fill(289,y0+23,end,y0+26,a);box(end-3,y0+20,7,9,white);
    }else if(r.value.equals("true")||r.value.equals("false")){
     boolean on=r.value.equals("true");box(424,y0+10,30,14,on?a:0xff534760);box(on?442:426,y0+12,10,10,on?0xff152328:0xffd9dce6);
    }else if(r.title.equals("Aspect slider")){
     int end=358+(int)(48*(KastSize.getConfig().customAspect-1));
     text(r.value,420,y0+5,a);g.fill(358,y0+23,455,y0+26,0xff514263);g.fill(358,y0+23,end,y0+26,a);box(end-3,y0+20,7,9,white);
    }else{
     if(!r.value.isBlank()&&font.width(r.value)<100){
      box(446-font.width(r.value),y0+7,font.width(r.value)+14,20,0x28000000|(a&0xffffff));
      if(r.value.length()==7&&r.title.endsWith(" color")&&r.value.startsWith("#"))box(430-font.width(r.value),y0+11,12,12,0xff000000|Integer.parseInt(r.value.substring(1),16));
     }
     text(r.value,453-font.width(r.value),y0+13,disabled?0xff929297:a);
    }
   }
   if(rows.size()>6){
    g.fill(470,72,474,291,0x40555566);
    box(469,thumbTop(),6,29,a);
   }
  }finally{p.popMatrix();g=null;}
 }
 int thumbTop(){return 72+scroll*190/(rows.size()-6);}
 void scrollToMouse(){
  scroll=Math.round(Math.clamp(my-72-thumbOffset,0,190)*Math.max(0,rows.size()-6)/190f);
 }
 void ratio(){dirty=true;var k=KastSize.getConfig();k.useCustomAspect=true;k.customAspect=1+Math.round(Math.clamp(mx-358,0,96)*200f/96)/100f;}
 boolean materialLocked(Row row){return row.title.equals("Crafting material rarity")&&!Loot.takeCraftingMaterials;}
 public boolean mouseClicked(MouseButtonEvent e,boolean twice){
  at(e.x(),e.y());collect();dirty=true;drag=-1;
  if(editing>=0){
   if(editor.isMouseOver(mx,my)){
    editor.mouseClicked(new MouseButtonEvent(mx,my,e.buttonInfo()),twice);
    return true;
   }
   cancelEdit();
  }
  if(e.button()!=InputConstants.MOUSE_BUTTON_LEFT)return false;
  listening=0;searching=hit(232,8,180,24);
  setFocused(searching?search:null);search.setFocused(searching);
  if(searching){
   if(mx>=392)search.setValue("");
   else search.mouseClicked(new MouseButtonEvent(mx,18,e.buttonInfo()),twice);
   return true;
  }
  if(rows.size()>6&&hit(466,72,13,219)){
   scrollDragging=true;
   int offset=my-thumbTop();
   thumbOffset=offset>=0&&offset<29?offset:14;
   if(offset<0||offset>=29)scrollToMouse();
   return true;
  }
  if(tab==0&&!flat()&&!saveError&&hit(401,47,63,19)){expandPage();return true;}
  if(!flat()&&(tab==0||tab==6)){
   int[] destinations=tab==0?pane:kuudraPanes;

   for(int i=0;i<destinations.length;i++)if(hit(tabX(i),47,tabWidth(i),19)){navigate(destinations[i]);return true;}
  }

  if(hit(444,6,32,28)){onClose();return true;}
  if(hit(414,6,30,28)){navigate(3);return true;}
  for(int i=0;i<tabs.length;i++)if(hit(7,sideY[i],97,21)){navigate(order[i]==0?pane[section]:order[i]==6?kuudraPanes[kuudraPage]:order[i]);return true;}
  for(int i=0;i<6&&scroll+i<rows.size();i++)if(hit(124,72+i*37,342,34)){
   Row r=rows.get(scroll+i);
   if(overPath(r,72+i*37)){reveal(r);return true;}
   if(r.header!=null&&(r.run==null||mx<419)){
    String name=r.header.name;
    if(!expanded.add(name))expanded.remove(name);
    return true;
   }
   if((r.child&&mx<132)||materialLocked(r))return true;
   if(slider(r.title)&&mx>=285&&my>=90+i*37){sliding=r.title;slide();return true;}
   if(r.title.equals("Aspect slider")){if(mx>=355){drag=i;ratio();}}else {r.run.run();if(r.tab==15){Roster.dirty=true;Roster.save();}if(editing>=0){editor.setX(r.child?142:134);editor.setY(91+i*37);return true;}Prefs.save();if(r.tab==1)KastSize.saveConfig();}return true;
  }
  return true;
 }
 public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
  if(scrollDragging){at(e.x(),e.y());scrollToMouse();return true;}
  if(editing>=0){at(e.x(),e.y());editor.mouseDragged(new MouseButtonEvent(mx,my,e.buttonInfo()),dx/scale,dy/scale);return true;}
  if(sliding!=null){at(e.x(),e.y());slide();return true;}if(drag<0)return false;at(e.x(),e.y());ratio();return true;}
 public boolean mouseReleased(MouseButtonEvent e){
  if(scrollDragging){scrollDragging=false;return true;}
  if(editing>=0){at(e.x(),e.y());editor.mouseReleased(new MouseButtonEvent(mx,my,e.buttonInfo()));return true;}
  if(sliding!=null){sliding=null;Roster.save();Prefs.save();}if(drag>=0)KastSize.saveConfig();drag=-1;return true;}
 public boolean mouseScrolled(double x,double y,double dx,double dy){if(editing>=0)return true;at(x,y);collect();
  for(int i=0;i<6&&scroll+i<rows.size();i++){
   String name=rows.get(scroll+i).title;
   if(slider(name)&&hit(285,90+i*37,175,13)){updateSlider(name,current(name)+(int)Math.signum(dy));Roster.save();Prefs.save();return true;}
  }
  dirty=true;scroll-=Math.signum(dy);collect();return true;}
 public boolean charTyped(CharacterEvent e){
  if(editing>=0){editor.charTyped(e);return true;}
  return searching&&search.charTyped(e);
 }
 public boolean keyReleased(KeyEvent e){
  if(editing>=0){editor.keyReleased(e);return true;}
  return super.keyReleased(e);
 }
 public boolean keyPressed(KeyEvent e){
  dirty=true;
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
 public void removed(){Roster.save();cancelEdit();Prefs.save();KastSize.saveConfig();super.removed();}
}