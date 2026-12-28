package snowrain.ui;
import java.nio.file.*;
import java.util.Properties;
public final class Prefs {
 public static boolean copyChat=true,copyFeedback=true;
 public static boolean align=true,enabled, allies=true, invisible=true;
 public static final int range=128,corpseRange=128,lootRange=128;
 public static int theme=4,menuKey,espKey;
 public static boolean valid(int k){return k>0&&k<512&&k!=41&&k!=42&&k!=76&&!(k>=58&&k<=69)&&!(k>=104&&k<=115);}
 static int binding(Properties p,String id){
  try{int k=Integer.parseInt(p.getProperty(id,"0"));return valid(k)?k:0;}catch(NumberFormatException e){return 0;}
 }
 static boolean ping=true,tps=true,hud=true,fps=true,coords=false,timer=true,right=false,dead=true,alive=true;
 static int accent(){return Styles.current().accent();}
 static final java.util.regex.Pattern CORPSE=java.util.regex.Pattern.compile("(?i)\\bcorpse\\b");
 public static boolean corpseName(String s){return CORPSE.matcher(s).find();}
 public static int tint(boolean dead){return dead?(Prefs.dead?Palette.CORPSE.rgb:0):(alive?Palette.ALIVE.rgb:0);}
 static int rosterKey=com.mojang.blaze3d.platform.InputConstants.KEY_H,rosterMenu;
 static boolean portals; static final int portalRange=128;
 static boolean floorLoot=true,floorMarker=true;
 // Ranges are always the maximum now. A saved 0 used to mean off.
 static boolean off(Properties p,String key){return "0".equals(p.getProperty(key));}
 public static boolean poisonGfs,twilight,poisonT5;
 public static int poisonTarget=64;
 public static boolean pearls,pearlTimer;
 public static int pearlThreshold=8,pearlDelay=5;
 static int fluxVolume=55;
 static final Path file=Path.of("config","necroniscool.properties");
 static final Properties menuState=new Properties();
 private static final Properties retained=new Properties();
 static {load();}
 static void load(){
  Path src=file;
  if(Files.notExists(file)){
   Path legacy=file.resolveSibling("snowrainplus.properties");
   if(Files.isRegularFile(legacy)){
    try{Files.move(legacy,file);}
    catch(java.io.IOException e){
     if(!Files.exists(file))src=legacy;
     System.err.println("NIC config migration: "+e);
    }
   }else src=file.resolveSibling("ravenoutline.properties");
  }
  if(!Files.exists(src))return;
  try(var in=Files.newInputStream(src)){
   Properties p=new Properties();p.load(in);
   menuState.clear();retained.clear();
   for(String k:p.stringPropertyNames()){
    if(k.startsWith("menu.view."))menuState.setProperty(k,p.getProperty(k));
    else if(k.startsWith("kuudra.")||k.startsWith("hud.kuudra.")||k.startsWith("stats.")||
            k.startsWith("repeat.")||k.startsWith("scout."))retained.setProperty(k,p.getProperty(k));
   }
   menuKey=binding(p,"menuKey");espKey=binding(p,"espKey");if(menuKey==espKey)espKey=0;
    alive=Boolean.parseBoolean(p.getProperty("alive",Boolean.toString(alive))); dead=Boolean.parseBoolean(p.getProperty("dead",Boolean.toString(dead))); right=Boolean.parseBoolean(p.getProperty("right",Boolean.toString(right))); timer=Boolean.parseBoolean(p.getProperty("timer",Boolean.toString(timer))); coords=Boolean.parseBoolean(p.getProperty("coords",Boolean.toString(coords))); fps=Boolean.parseBoolean(p.getProperty("fps",Boolean.toString(fps))); hud=Boolean.parseBoolean(p.getProperty("hud",Boolean.toString(hud)));
   allies=Boolean.parseBoolean(p.getProperty("allies","true"));
   invisible=Boolean.parseBoolean(p.getProperty("invisible","true"));
   try{theme=Math.clamp(Integer.parseInt(p.getProperty("theme","4")),0,Styles.CUSTOM);}catch(NumberFormatException ignored){}
   align=Boolean.parseBoolean(p.getProperty("align","true"));
   enabled=Boolean.parseBoolean(p.getProperty("playerESP","false"));
   Chests.enabled=Boolean.parseBoolean(p.getProperty("chestESP","false"));
   Combat.load(p);Handling.load(p);fluxVolume=Alerts.number(p,"flux.volume",55,0,100);
   LastHit.enabled=Boolean.parseBoolean(p.getProperty("target.damage","true"));
   Loot.load(p);
   poisonGfs=Boolean.parseBoolean(p.getProperty("kuudra.poisonGfs","false"));
   twilight=Boolean.parseBoolean(p.getProperty("kuudra.twilight","false"));
   poisonT5=Boolean.parseBoolean(p.getProperty("kuudra.poisonT5","false"));
   poisonTarget=Alerts.number(p,"kuudra.poisonTarget",64,1,64);
   pearls=Boolean.parseBoolean(p.getProperty("kuudra.pearls","false"));
   pearlTimer=Boolean.parseBoolean(p.getProperty("kuudra.pearlTimer","false"));
   pearlThreshold=Alerts.number(p,"kuudra.pearlThreshold",8,0,15);
   pearlDelay=Alerts.number(p,"kuudra.pearlDelay",5,1,60);
   nic.kuudra.Tracker.party=Boolean.parseBoolean(p.getProperty("kuudra.party","true"));
   ping=Boolean.parseBoolean(p.getProperty("ping","true"));tps=Boolean.parseBoolean(p.getProperty("tps","true"));
   Alerts.load(p);
   for(var color:Palette.values())color.load(p);
   Loot.cps=Alerts.number(p,"loot.cps",8,1,20);
   Loot.randomDelay=Alerts.number(p,"loot.random",0,0,500);
   Loot.firstDelay=Alerts.number(p,"loot.first",150,0,500);
   portals=Boolean.parseBoolean(p.getProperty("portals","false"));
   Loot.minimum=Alerts.number(p,"loot.minimum",0,0,100);
   Loot.takeCraftingMaterials=Boolean.parseBoolean(p.getProperty("loot.takeCraftingMaterials",p.getProperty("loot.unpriced","false")));
   Loot.materialTier=Tier.setting(p.getProperty("loot.materialTier","RARE"));
   Scout.load(p);HeldClicks.load(p);KuudraHud.load(p);KuudraActions.load(p);
   Layout.load(p);
   for(int i=0;i<3;i++){
    String msg=p.getProperty("msg."+i,ChatKeys.messages[i]);
    ChatKeys.messages[i]=ChatKeys.validText(msg)?msg:"";
    int key=binding(p,"bind."+i);
    if(key==menuKey||key==espKey||ChatKeys.messages[i].isBlank())key=0;
    for(int j=0;j<i;j++)if(key==ChatKeys.keys[j])key=0;
    ChatKeys.keys[i]=key;
   }
   Zoom.key=p.containsKey("zoom.key")?binding(p,"zoom.key"):com.mojang.blaze3d.platform.InputConstants.KEY_C;
   if(Zoom.key==menuKey||Zoom.key==espKey)Zoom.key=0;
   for(int k:ChatKeys.keys)if(Zoom.key==k)Zoom.key=0;
   rosterKey=p.containsKey("roster.key")?binding(p,"roster.key"):com.mojang.blaze3d.platform.InputConstants.KEY_H;
   rosterMenu=binding(p,"roster.menu");
   for(int k:new int[]{menuKey,espKey,Zoom.key,ChatKeys.keys[0],ChatKeys.keys[1],ChatKeys.keys[2]}){
    if(k==rosterKey)rosterKey=0;if(k==rosterMenu)rosterMenu=0;
   }
   if(rosterKey==rosterMenu)rosterMenu=0;
   Zoom.base=switch(p.getProperty("zoom.base","4")){case "2"->2;case "8"->8;case "16"->16;default->4;};
   Zoom.smooth=Boolean.parseBoolean(p.getProperty("zoom.smooth","true"));
   Zoom.scroll=Boolean.parseBoolean(p.getProperty("zoom.scroll","true"));
   Zoom.slow=Boolean.parseBoolean(p.getProperty("zoom.slow","true"));
   copyChat=Boolean.parseBoolean(p.getProperty("chat.copy","true"));
   copyFeedback=Boolean.parseBoolean(p.getProperty("chat.feedback","true"));
   floorMarker=Boolean.parseBoolean(p.getProperty("floorMarker","true"));
   floorLoot=Boolean.parseBoolean(p.getProperty("floorLoot","true"));if(off(p,"lootRange"))floorLoot=false;
   if(off(p,"range"))alive=false;
   if(off(p,"corpseRange"))dead=false;
   if(off(p,"portalRange"))portals=false;
   if(off(p,"chestRadius"))Chests.enabled=false;
   Opened.hide=Boolean.parseBoolean(p.getProperty("opened.hide","true"));
   Loot.override=Boolean.parseBoolean(p.getProperty("loot.override","true"));
   Loot.tier=Tier.setting(p.getProperty("loot.tier","RARE"));
   Pickup.load(p);
  }catch(Exception e){saveError=true;System.err.println(e);}
 }
 public static boolean saveError;
 public static void save(){
  try{Files.createDirectories(file.getParent());
   Properties p=new Properties();p.putAll(retained);p.putAll(menuState);
   p.setProperty("menuKey",""+menuKey);p.setProperty("espKey",""+espKey);
   p.setProperty("theme",""+theme);
   p.setProperty("hud",""+hud);p.setProperty("fps",""+fps);p.setProperty("timer",""+timer);
   p.setProperty("coords",""+coords);p.setProperty("align",""+align);
   p.setProperty("alive",""+alive);p.setProperty("dead",""+dead);
   p.setProperty("allies",""+allies);p.setProperty("invisible",""+invisible);
   for(int i=0;i<3;i++){p.setProperty("msg."+i,ChatKeys.messages[i]);p.setProperty("bind."+i,""+ChatKeys.keys[i]);}
   p.setProperty("playerESP",""+enabled);p.setProperty("chestESP",""+Chests.enabled);
   Combat.save(p);Handling.save(p);p.setProperty("flux.volume",""+fluxVolume);
   p.setProperty("target.damage",""+LastHit.enabled);
   p.setProperty("loot.auto",""+(Loot.mode==Loot.Mode.AUTO));
   p.setProperty("smartLoot",""+(Loot.mode==Loot.Mode.SMART));
   p.setProperty("lootButton",""+Loot.button);p.setProperty("kuudra.pearls",""+pearls);
   p.setProperty("kuudra.poisonGfs",""+poisonGfs);
   p.setProperty("kuudra.twilight",""+twilight);
   p.setProperty("kuudra.poisonT5",""+poisonT5);
   p.setProperty("kuudra.poisonTarget",""+poisonTarget);
   p.setProperty("kuudra.pearlTimer",""+pearlTimer);
   p.setProperty("kuudra.pearlThreshold",""+pearlThreshold);
   p.setProperty("kuudra.pearlDelay",""+pearlDelay);
   p.setProperty("kuudra.party",""+nic.kuudra.Tracker.party);
   p.setProperty("ping",""+ping);p.setProperty("tps",""+tps);
   p.setProperty("zoom.key",""+Zoom.key);p.setProperty("zoom.base",""+Zoom.base);
   p.setProperty("zoom.smooth",""+Zoom.smooth);p.setProperty("zoom.scroll",""+Zoom.scroll);
   p.setProperty("chat.copy",""+copyChat);p.setProperty("chat.feedback",""+copyFeedback);
   p.setProperty("floorMarker",""+floorMarker);
   p.setProperty("zoom.slow",""+Zoom.slow);p.setProperty("floorLoot",""+floorLoot);
   Alerts.save(p);
   p.setProperty("opened.hide",""+Opened.hide);
   p.setProperty("loot.override",""+Loot.override);
   p.setProperty("loot.tier",Loot.tier.name());
   Pickup.save(p);
   for(var color:Palette.values())p.setProperty(color.key(),color.hex());
   p.setProperty("roster.key",""+rosterKey);p.setProperty("roster.menu",""+rosterMenu);
   p.setProperty("loot.cps",""+Loot.cps);
   p.setProperty("loot.random",""+Loot.randomDelay);
   p.setProperty("loot.first",""+Loot.firstDelay);
   p.setProperty("portals",""+portals);
   p.setProperty("loot.minimum",""+Loot.minimum);
   p.setProperty("loot.takeCraftingMaterials",""+Loot.takeCraftingMaterials);
   p.setProperty("loot.materialTier",Loot.materialTier.name());
   Scout.save(p);HeldClicks.save(p);KuudraHud.save(p);KuudraActions.save(p);
   Layout.save(p);
   Path temp=Files.createTempFile(file.getParent(),"nic-",".tmp");
   try(var out=Files.newOutputStream(temp)){p.store(out,"NIC");}
   try{Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
   catch(AtomicMoveNotSupportedException unavailable){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}
   saveError=false;
  }catch(Exception e){saveError=true;System.err.println(e);}
 }

 public static boolean accept(double d,boolean friend,boolean hidden){
  return enabled&&range>0&&d<=range*range&&(allies||!friend)&&(invisible||!hidden);
 }
}