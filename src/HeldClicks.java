package snowrain.ui;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import snowrain.mixin.ClickQueue;

final class HeldClicks {
 static boolean enabled,onlyListed,skipBreaker=true,termOnly=true;
 static int termRate=10;
 private static final class Side {
  final String label;
  final Set<String> allowed=new TreeSet<>();
  int rate=10,key;
  boolean repeat=true;
  double due;
  Side(String label){this.label=label;}
  String path(){return "repeat."+label+".";}
  void load(Properties p){
   String k=path();
   repeat=Boolean.parseBoolean(p.getProperty(k+"on","true"));
   rate=Alerts.number(p,k+"rate",10,6,44);
   key=Prefs.binding(p,k+"key");
   allowed.clear();
   for(String id:p.getProperty(k+"items","").split("\n"))if(!id.isBlank())allowed.add(id);
  }
  void save(Properties p){
   String k=path();
   p.setProperty(k+"on",""+repeat);p.setProperty(k+"rate",""+rate);
   p.setProperty(k+"key",""+key);p.setProperty(k+"items",String.join("\n",allowed));
  }
  void rows(Menu m,int id){
   m.add(Menu.GENERAL,label+" click","Used when Terminator only is off.",repeat,()->repeat=!repeat);
    m.add(Menu.GENERAL,label+" CPS","Clicks per second while held.",rate/2.0,()->{});
    m.bind(id,label+" hold key","Leave unbound to use the normal mouse control.",key);
    String item=itemKey(Minecraft.getInstance());
    m.add(Menu.GENERAL,label+" allowlist",item.isEmpty()?"Hold a SkyBlock item to add or remove it.":Minecraft.getInstance().player.getMainHandItem().getHoverName().getString()+"  /  "+allowed.size()+" listed",
     item.isEmpty()?"No item":allowed.contains(item)?"Remove":"Add",()->{if(!item.isEmpty()&&!allowed.remove(item))allowed.add(item);});
  }
  boolean heldDown(KeyMapping mapping){return key==0?mapping.isDown():InputConstants.isKeyDown(key);}
  void fire(KeyMapping mapping,int speed,double now){
   if(now<due)return;
   ClickQueue q=(ClickQueue)(Object)mapping;
   if(q.nicQueued()==0)q.nicQueue(1);
   due=now+2000.0/speed+(Math.random()-.5)*60;
  }
 }
 static final Side left=new Side("Left"),right=new Side("Right");
 static int key(int id){return id==11?left.key:right.key;}
 static void bind(int id,int k){(id==11?left:right).key=k;}
 static int rate(String name){return name.equals("Left CPS")?left.rate:right.rate;}
 static void rate(String name,int n){(name.equals("Left CPS")?left:right).rate=n;}
 static String itemKey(Minecraft m){
  if(m.player==null||m.player.getMainHandItem().isEmpty())return "";
  var stack=m.player.getMainHandItem();
  var data=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
  String uuid=data.getString("uuid").orElse("");
  if(!uuid.isBlank())return uuid;
  String id=data.getString("id").orElse("");
  return id.isBlank()?stack.getHoverName().getString().replace('\n',' '):id;
 }
 static String held(Minecraft m){
  if(m.player==null)return "";
  return m.player.getMainHandItem().getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getString("id").orElse("");
 }
 static void load(Properties p){
  enabled=Boolean.parseBoolean(p.getProperty("repeat.enabled","false"));
  onlyListed=Boolean.parseBoolean(p.getProperty("repeat.allowed","false"));
  skipBreaker=Boolean.parseBoolean(p.getProperty("repeat.breaker","true"));
  termOnly=Boolean.parseBoolean(p.getProperty("repeat.term","true"));
  termRate=Alerts.number(p,"repeat.cps",10,6,50);
  left.load(p);right.load(p);
 }
 static void save(Properties p){
  p.setProperty("repeat.enabled",""+enabled);p.setProperty("repeat.allowed",""+onlyListed);
  p.setProperty("repeat.breaker",""+skipBreaker);p.setProperty("repeat.term",""+termOnly);
  p.setProperty("repeat.cps",""+termRate);left.save(p);right.save(p);
 }
 static void settings(Menu m){
  m.group(Menu.GENERAL,"Held auto clicker","Held auto clicker","Repeat clicks while holding a mouse button or assigned key.",enabled,()->enabled=!enabled,()->{
  m.add(Menu.GENERAL,"Terminator only","Hold use with a Terminator to repeat attacks.",termOnly,()->termOnly=!termOnly);
  m.add(Menu.GENERAL,"Terminator CPS","Attack rate for Terminator only mode.",termRate/2.0,()->{});
  m.add(Menu.GENERAL,"Allowlist only","Restrict each action to its saved SkyBlock items.",onlyListed,()->onlyListed=!onlyListed);
  m.add(Menu.GENERAL,"Block Dungeon Breaker","Skip the Dungeon Breaker tool.",skipBreaker,()->skipBreaker=!skipBreaker);
  left.rows(m,11);right.rows(m,12);
  });
 }
 static void tick(Minecraft m){
  if(!enabled||dev.targethealth.client.Extras.killed||KuudraActions.busy()||m.player==null||m.level==null||m.gui.screen()!=null||m.gui.overlay()!=null||
     !m.isWindowActive()||m.isPaused()||!m.player.isAlive()||m.player.isSpectator()||Scout.active())return;
  var attack=m.options.keyAttack;
  var use=m.options.keyUse;
  boolean l=termOnly?use.isDown():left.repeat&&left.heldDown(attack);
  boolean r=!termOnly&&right.repeat&&right.heldDown(use);
  if(!l&&!r||!nic.kuudra.Waypoints.inHollow(m))return;
  String id=held(m);
  if(skipBreaker&&id.equals("DUNGEONBREAKER")||termOnly&&!id.equals("TERMINATOR"))return;
  double now=System.nanoTime()/1000000.0;
  String item=onlyListed?itemKey(m):"";
  if(l&&(!onlyListed||left.allowed.contains(item)))left.fire(attack,termOnly?termRate:left.rate,now);
  if(r&&(!onlyListed||right.allowed.contains(item)))right.fire(use,right.rate,now);
 }
}
