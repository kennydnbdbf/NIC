package snowrain.ui;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

final class Pickup {
 static boolean enabled=true,sound=true,show=true;
 static int tone=2,volume=100;
 static Tier threshold=Tier.RARE;
 static final String DEFAULT="RARE LOOT!";
 static String title=DEFAULT;
 static void load(Properties p){
  enabled=Boolean.parseBoolean(p.getProperty("pickup.enabled","true"));
  sound=Boolean.parseBoolean(p.getProperty("pickup.sound","true"));
  show=Boolean.parseBoolean(p.getProperty("pickup.show","true"));
  threshold=Tier.setting(p.getProperty("pickup.tier","RARE"));
  title=p.getProperty("pickup.title",DEFAULT);
  if(title.isBlank()||title.length()>64)title=DEFAULT;
  tone=Alerts.number(p,"pickup.tone",2,0,Alerts.tones.length-1);
  volume=Alerts.number(p,"pickup.volume",100,0,100);
 }
 static void save(Properties p){
  p.setProperty("pickup.enabled",""+enabled);p.setProperty("pickup.sound",""+sound);
  p.setProperty("pickup.show",""+show);p.setProperty("pickup.title",title);
  p.setProperty("pickup.tier",threshold.name());p.setProperty("pickup.tone",""+tone);
  p.setProperty("pickup.volume",""+volume);
 }
 record Key(Object item,Object model,String name){
  Key(ItemStack s){this(s.getItem(),s.get(DataComponents.ITEM_MODEL),s.getHoverName().getString());}
 }
 static Map<Key,Integer> before=new HashMap<>(),now=new HashMap<>();
 static final Map<Key,ItemStack> sample=new HashMap<>();
 static Object playerId;
 static long ready,next;
 static void reset(){
  before.clear();now.clear();sample.clear();playerId=null;next=0;
 }
 static void add(ItemStack s){
  if(s.isEmpty()||Loot.menuItem(s))return;
  var key=new Key(s);now.merge(key,s.getCount(),Integer::sum);sample.put(key,s);
 }
 static boolean finish(ItemStack carried,boolean armed,long time){
  // Preserve only previously owned units on the cursor during a move.
  if(!carried.isEmpty()){
   var key=new Key(carried);
   int missing=before.getOrDefault(key,0)-now.getOrDefault(key,0);
   if(missing>0)now.merge(key,Math.min(missing,carried.getCount()),Integer::sum);
  }
  boolean fire=false;
  for(var entry:sample.entrySet()){
   var key=entry.getKey();
   if(now.get(key)<=before.getOrDefault(key,0))continue;
   Tier tier=Tier.of(entry.getValue());
   if(armed&&time>=next&&threshold.accepts(tier))fire=true;
  }
  var swap=before;before=now;now=swap;now.clear();sample.clear();
  if(fire)next=time+1_000_000_000L;
  return fire;
 }
 static void tick(Minecraft mc){
  var player=mc.player;
  if(!enabled||!Chests.active()||player==null||mc.level==null){
   if(playerId!=null)reset();return;
  }
  long time=System.nanoTime();
  if(!player.getUUID().equals(playerId)){
   reset();playerId=player.getUUID();ready=time+2_000_000_000L;
  }
  // InventoryMenu includes armor, offhand and personal crafting slots. Skip output.
  var slots=player.inventoryMenu.slots;
  for(int i=1;i<slots.size();i++)add(slots.get(i).getItem());
  if(!finish(player.containerMenu.getCarried(),time>=ready,time))return;
  if(show&&dev.targethealth.client.Extras.graphics)mc.gui.hud.setTitle(snowrain.ui.RavenWidget.PICKUP.mark(Component.literal(title).withColor(Palette.PICKUP.rgb&0xffffff)));
  if(sound&&volume>0)player.playSound(switch(tone){
   case 1->SoundEvents.ANVIL_LAND;case 2->SoundEvents.EXPERIENCE_ORB_PICKUP;default->SoundEvents.BELL_BLOCK;
  },volume/100f,1f);
 }
}
