package snowrain.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import java.util.regex.Pattern;
public final class Targets {
 static final Pattern BODY=Pattern.compile("(?i)\\b(?:corpse|dead body|dead player|fallen player)\\b|['’]s body\\b|^dead$");
 public static boolean bodyLabel(String s){return BODY.matcher(s).find();}
 public static boolean chestPath(String path){return path.startsWith("item/gameplay/chests/")||path.startsWith("gameplay/chests/");}
 public static boolean chest(Entity e){return model(e,false);}
 static boolean model(Entity e,boolean portal){
  ItemStack item;
  if(e instanceof Display.ItemDisplay display){
   var state=display.itemRenderState();if(state==null)return false;
   item=state.itemStack();
  }else if(e instanceof ArmorStand stand)item=stand.getItemBySlot(EquipmentSlot.HEAD);
  else return false;
  var model=item.get(DataComponents.ITEM_MODEL);
  return model!=null&&model.getNamespace().equals("hypixel_ravengard")&&(portal?exit(model.getPath()):chestPath(model.getPath()));
 }
 static boolean exit(String path){return path.equals("item/gameplay/portals/exit_portal")||path.equals("gameplay/portals/exit_portal");
 }
 static boolean lootPath(String path){
  if(path.startsWith("item/"))path=path.substring(5);
  return path.startsWith("weapons/")||path.startsWith("armor/")||path.startsWith("accessories/")||
   path.startsWith("consumables/")||path.startsWith("crafting/")||path.startsWith("gameplay/consumables/")||
   path.startsWith("gameplay/trinkets/")||path.startsWith("gameplay/lootbags/")||path.equals("gameplay/lootbag");
 }
 static boolean loot(Entity e){
  ItemStack item;
  if(e instanceof Display.ItemDisplay d&&d.itemRenderState()!=null)item=d.itemRenderState().itemStack();
  else if(e instanceof net.minecraft.world.entity.item.ItemEntity drop)return !drop.getItem().isEmpty();
  else if(e instanceof ArmorStand stand&&stand.isInvisible())item=stand.getItemBySlot(EquipmentSlot.HEAD);
  else return false;
  var model=item.get(DataComponents.ITEM_MODEL);
  return model!=null&&model.getNamespace().equals("hypixel_ravengard")&&lootPath(model.getPath());
 }
 static boolean floor(Entity e,Player me){
  return e!=me&&loot(e)&&Chests.center(e).distanceToSqr(me.position())<=Prefs.lootRange*Prefs.lootRange;
 }
 static boolean corpse(Entity e){
  if(e instanceof LivingEntity living&&(living.isDeadOrDying()||living.deathTime>0||living.getPose()==Pose.DYING))return e instanceof Avatar;
  if(e instanceof Avatar&&e.getPose()==Pose.SLEEPING)return true;
  return e.hasCustomName()&&bodyLabel(e.getCustomName().getString());
 }
 public static int color(Entity e){
  if(!Chests.active())return 0;
  boolean chest=Chests.enabled&&Chests.radius>0,loot=Prefs.floorLoot&&Prefs.lootRange>0;
  boolean dead=Prefs.enabled&&Prefs.dead&&Prefs.corpseRange>0;
  boolean live=Prefs.enabled&&Prefs.alive&&Prefs.range>0;
  boolean portal=Prefs.portals&&Prefs.portalRange>0;
  if(!portal&&!chest&&!loot&&!dead&&!live)return 0;
  var mc=Minecraft.getInstance();
  if(mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen)return 0;
  Player me=mc.player;
  if(me==null||e==me)return 0;
  if(portal&&model(e,true)&&Chests.center(e).distanceToSqr(me.position())<=Prefs.portalRange*Prefs.portalRange)return Palette.PORTAL.rgb;
  if(chest&&chest(e)){
   var c=Chests.center(e);
   return c.distanceToSqr(me.position())<=Chests.radius*Chests.radius&&!Opened.chestHidden(c)?Palette.CHEST.rgb:0;
  }
  if(loot&&floor(e,me))return Palette.FLOOR.rgb;
  if((!dead&&!live)||e.isSpectator()||(!(e instanceof Player)&&!dead))return 0;
  boolean ally=e.isAlliedTo(me);
  if(!Prefs.allies&&ally)return 0;
  if(corpse(e))return dead&&e.distanceToSqr(me)<=Prefs.corpseRange*Prefs.corpseRange&&!Opened.corpseHidden(e)?Prefs.tint(true):0;
  if(!live||!(e instanceof Player)||e.distanceToSqr(me)>Prefs.range*Prefs.range)return 0;
  if(!Prefs.invisible&&e.isInvisible())return 0;
  return livingColor(ally);
 }
 static int livingColor(boolean ally){return ally?Palette.TEAM.rgb:Palette.ALIVE.rgb;
 }
}
