package snowrain.ui;
import java.util.*;
import java.util.regex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.*;

final class Wand {
 static final double RANGE=13;
 private static final Pattern LABEL=Pattern.compile("(?i)(?:\\bcool\\s*down\\b|\\bcd\\b|\\ue22e)");
 private static final String AMOUNT="((?:\\d{1,5}(?:[.,]\\d{1,4})?|[.,]\\d{1,4}))";
 private static final String UNIT="(milliseconds?|ms|minutes?|mins?|m|seconds?|secs?|s|ticks?|t)\\b";
 private static final Pattern AFTER=Pattern.compile("(?i)^[\\s:=\\-]*"+AMOUNT+"\\s*"+UNIT+"?");
 private static final Pattern BEFORE=Pattern.compile("(?i)(?<![\\d.,+%-])"+AMOUNT+"\\s*"+UNIT+"\\s*$");
 private static final Map<Identifier,Long> deadlines=new HashMap<>();
 private static ItemLore cached;
 private static long interval;
 static void reset(){deadlines.clear();cached=null;interval=0;}
 static boolean model(Identifier id){
  if(id==null||!id.getNamespace().equals("hypixel_ravengard"))return false;
  String path=id.getPath();
  if(path.startsWith("item/"))path=path.substring(5);
  return !path.endsWith("_greyed")&&(path.startsWith("weapons/staves/")||path.startsWith("weapons/sceptres/")||path.startsWith("weapons/wands/"));
 }
 static long duration(String text){
  String line=net.minecraft.ChatFormatting.stripFormatting(text).replace('\u00a0',' ');
  Matcher label=LABEL.matcher(line);
  while(label.find()){
   String suffix=line.substring(label.end()).replaceAll("[\\p{Co}\\p{Cf}]","").strip();
   Matcher n=AFTER.matcher(suffix);
   if(!n.find()||!suffix.substring(n.end()).stripLeading().matches("(?:$|[()\\[\\]•|].*)")){
    n=BEFORE.matcher(line.substring(0,label.start()));
    if(!n.find())continue;
   }
   String u=n.group(2)==null?"s":n.group(2).toLowerCase(Locale.ROOT);
   int scale=u.equals("ms")||u.startsWith("milli")?1:u.startsWith("m")?60000:u.startsWith("t")?50:1000;
   long ms=(long)Math.ceil(Double.parseDouble(n.group(1).replace(',','.'))*scale);
   if(ms>0&&ms<=3600000)return ms;
  }
  return 0;
 }
 static long cooldown(ItemLore lore){
  if(lore==null)return 0;
  if(lore!=cached){
   cached=lore;interval=0;
   for(var line:lore.lines()){
    interval=duration(line.getString());
    if(interval>0)break;
   }
  }
  return interval;
 }
 // Ravengard's custom mobs use Interaction hitboxes attached to a model.
 private static boolean customMob(Minecraft m,Entity e){
  if(!(e instanceof Interaction)||!Loot.available)return false;
  Entity root=e.getRootVehicle();
  if(root instanceof Player||!root.isAlive())return false;
  try{
   for(Entity part:root.getIndirectPassengers())if(part instanceof Display.ItemDisplay display){
    String folder=com.seniors.ravengardplus.client.bestiary.Bestiary.folder(display);
    if(folder!=null&&com.seniors.ravengardplus.client.bestiary.BestiaryCatalog.forModel(m,folder)!=null)return true;
   }
  }catch(LinkageError ignored){return false;}
  return false;
 }
 static double distance(Vec3 start,Vec3 end,AABB box){
  if(box.contains(start))return 0;
  var point=box.clip(start,end);
  return point.isPresent()?start.distanceToSqr(point.get()):Double.POSITIVE_INFINITY;
 }
 private static boolean aimed(Minecraft m,Player p,boolean mobs){
  Vec3 start=p.getEyePosition(),end=p.pick(RANGE,1f,false).getLocation();
  Entity nearest=null;double limit=RANGE*RANGE;
  for(Entity e:m.level.getEntities(p,new AABB(start,end).inflate(.01),e->!e.isSpectator()&&e.isAlive()&&(e instanceof Player||e instanceof Mob||e instanceof Interaction))){
   double d=distance(start,end,e.getBoundingBox());
   if(d<=limit){limit=d;nearest=e;}
  }
  if(nearest==null||nearest.isAlliedTo(p)||Targets.corpse(nearest))return false;
  if(nearest instanceof Player other)return !other.isInvisibleTo(p)&&other.isPickable();
  return mobs&&(nearest instanceof Mob mob?mob.isPickable()&&!mob.isInvisibleTo(p):customMob(m,nearest));
 }
 static void tick(Minecraft m,boolean mobs){
  var p=m.player;
  if(p==null||m.level==null||m.gameMode==null||!m.isWindowActive()||m.gui.screen()!=null||
   m.getCameraEntity()!=p||!p.isAlive()||p.isSpectator()||p.isUsingItem()||m.gameMode.isDestroying()||m.options.keyUse.isDown())return;
  var stack=p.getMainHandItem();
  var id=stack.get(DataComponents.ITEM_MODEL);
  if(!model(id)||p.getCooldowns().isOnCooldown(stack))return;
  long now=Util.getMillis();
  if(now<deadlines.getOrDefault(id,0L))return;
  long delay=cooldown(stack.get(DataComponents.LORE));
  if(delay<=0||!aimed(m,p,mobs))return;
  deadlines.put(id,now+delay);
  m.gameMode.useItem(p,InteractionHand.MAIN_HAND);
 }
}

