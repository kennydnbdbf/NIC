package snowrain.ui;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.regex.*;
import java.util.function.*;

public final class Loot {
 enum Mode { OFF, SMART, AUTO }
 static Mode mode=Mode.OFF;
 static void toggle(Mode choice){mode=available&&mode!=choice?choice:Mode.OFF;}
 static void load(java.util.Properties p){
  button=switch(p.getProperty("lootButton","1")){case "2"->2;case "4"->4;case "5"->5;default->1;};
  mode=!available?Mode.OFF:Boolean.parseBoolean(p.getProperty("smartLoot"))?Mode.SMART:
   Boolean.parseBoolean(p.getProperty("loot.auto"))?Mode.AUTO:Mode.OFF;
 }
 static int button=InputConstants.MOUSE_BUTTON_LEFT;
 static String name(){return button==1?"Left":button==2?"Middle":button==4?"Mouse 4":"Mouse 5";}
 static void cycle(){button=button==2?1:button==1?4:button==4?5:2;}

 static int minimum;
 static boolean takeCraftingMaterials;
 static Tier materialTier=Tier.RARE;
 static boolean override=true;
 static Tier tier=Tier.RARE;
 static boolean containerTitle(String title,boolean corpse,int rows){
  if(BLOCK.matcher(title).find()||(corpse&&rows!=6))return false;
  boolean body=title.toLowerCase(java.util.Locale.ROOT).matches(".*(corpse|body|inventory|grave|remains|dead player).*");
  if(body)return corpse;
  if(title.equals(Component.translatable("container.chestDouble").getString()))return rows==6;
  if(title.equals(Component.translatable("container.chest").getString()))return !corpse;
  return allowed(title);
 }
 static boolean available=FabricLoader.getInstance().isModLoaded("ravengard-plus");
 static int cps=8,randomDelay=0,firstDelay=150;
 static long interval(int cps,int extra){return (1_000_000_000L+cps-1)/cps+extra*1_000_000L;}
 private static final Pattern LOOT=Pattern.compile("(?i)\\b(chests?|loot|looting|corpse|body|remains|grave|gravestone|backpack|dead body)\\b|\\w+['’]s inventory");
 private static final Pattern BLOCK=Pattern.compile("(?i)\\b(shop|sell|buy|salvage|trade|merchant|stash|storage|vault|bank|auction|crafting|inspect|upgrade|rewards?|preview|confirm|settings|cosmetics|profile|queue|skills|resurrection|quests|codex|trophies)\\b|[\\ue237-\\ue23d\\uf000\\uf001\\uf004\\uf00a-\\uf00c\\uf238\\uf256\\uf259\\uf263\\uf265\\uf267\\uf27f\\uf281]");
 private static final Pattern CHEST=Pattern.compile("[\\ue235\\ue236\\ue23e-\\ue242]");
 private static final Pattern FORMAT=Pattern.compile("§.");
 private static final Pattern EXTRA=Pattern.compile("(?i)\\b(?:crowns?(?: value)?|value in crowns?)\\s*[:=]\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*([km]?)\\b");
 static String clean(String s){return FORMAT.matcher(s).replaceAll("").strip();}
 public static boolean allowed(String title){
  String t=clean(title);
  return !BLOCK.matcher(t).find()&&(CHEST.matcher(t).find()||LOOT.matcher(t).find());
 }
 static class Price {
  static boolean inside(){return com.seniors.ravengardplus.client.Ravengard.inside();}
  static double find(ItemStack item){return com.seniors.ravengardplus.client.item.LoreValueParser.find(item,"Crown");}
 }
 static boolean menuItem(ItemStack item){
  var model=item.get(DataComponents.ITEM_MODEL);
  return model!=null&&model.getNamespace().equals("hypixel_ravengard")&&model.getPath().startsWith("ui/");
 }
 public static double extra(String text){
  Matcher m=EXTRA.matcher(clean(text));
  if(!m.find())return 0;
  double n=Double.parseDouble(m.group(1).replace(",",""));
  return n*(m.group(2).equalsIgnoreCase("k")?1000:m.group(2).equalsIgnoreCase("m")?1000000:1);
 }
 public static double value(ItemStack item){return score(item,-1,false);}
 static double score(ItemStack item,int threshold,boolean takeMaterials){
  if(!available||item.isEmpty()||menuItem(item))return 0;
  try{
   double unit=Price.find(item);
   if(unit<0){
    var lore=item.get(DataComponents.LORE);
    if(lore!=null)for(var line:lore.lines()){
     String text=line.getString();
     if(EXTRA.matcher(clean(text)).find()){unit=extra(text);break;}
    }
   }
   if(!Double.isFinite(unit))return 0;
   if(unit<0){
    if(!takeMaterials)return 0;
    Tier rarity=Tier.of(item);
    if(rarity!=null)return materialTier.accepts(rarity)?Double.MIN_VALUE:0;
    // With no tier, preserve the previous enabled-toggle fallback below.
   }
   boolean bypass=threshold>=0&&override&&(unit<0||unit<threshold)
    &&(tier==Tier.COMMON||tier.accepts(Tier.of(item)));
   if(unit<0)return takeMaterials||bypass?Double.MIN_VALUE:0;
   if(unit<threshold&&!bypass)return 0;
   if(unit==0)return threshold<0?0:2*Double.MIN_VALUE;
   double total=unit*item.getCount();
   return total>0&&Double.isFinite(total)?total:0;
  }catch(LinkageError err){available=false;mode=Mode.OFF;return 0;}
  catch(RuntimeException invalid){return 0;}
 }
 public static int best(int size,IntToDoubleFunction scores,IntPredicate canTake){
  int result=-1;double high=0;
  for(int i=0;i<size;i++){
   double score=scores.applyAsDouble(i);
   if(Double.isFinite(score)&&score>high&&canTake.test(i)){result=i;high=score;}
  }
  return result;
 }
 static boolean fits(ChestMenu menu,int n,ItemStack stack){
  int left=stack.getCount();
  for(int i=n;i<n+36;i++){
   Slot slot=menu.getSlot(i);ItemStack dest=slot.getItem();
   if(!slot.mayPlace(stack))continue;
   if(dest.isEmpty()||ItemStack.isSameItemSameComponents(dest,stack))
    left-=Math.max(0,slot.getMaxStackSize(stack)-dest.getCount());
   if(left<=0)return true;
  }
  return false;
 }
 static boolean recognized(ContainerScreen screen,ChestMenu menu,int n){
  String raw=clean(screen.getTitle().getString());
  if(BLOCK.matcher(raw).find())return false;
  if(allowed(raw)||raw.equals(Component.translatable("container.chest").getString())||
   raw.equals(Component.translatable("container.chestDouble").getString()))return true;
  if(!Price.inside()||com.seniors.ravengardplus.client.Ravengard.isSalvagingMenu(screen))return false;
  String plain=raw.replaceAll("[\\p{Co}\\p{Cf}]","").strip();
  boolean opaque=plain.isEmpty()||plain.matches("(?:\\[[^\\]]+\\] )?\\w{1,16}");
  for(int i=0;i<n;i++){
   ItemStack stack=menu.getSlot(i).getItem();
   if(stack.isEmpty())continue;
   var model=stack.get(DataComponents.ITEM_MODEL);
   if(model!=null&&model.toString().equals("hypixel_ravengard:ui/menu/overlay/chest"))return true;
   if(opaque&&value(stack)>0)return true;
  }
  return false;
 }
 static boolean take(Minecraft mc,ContainerScreen screen){
  ChestMenu menu=screen.getMenu();var p=mc.player;
  if(p==null||mc.gameMode==null||p.isSpectator()||mc.gui.screen()!=screen||
    p.containerMenu!=menu||!menu.getCarried().isEmpty())return false;
  int n=menu.getRowCount()*9;
  if(n<9||n>54||menu.slots.size()!=n+36||!recognized(screen,menu,n))return false;
  int i=best(n,j->score(menu.getSlot(j).getItem(),minimum,takeCraftingMaterials),j->menu.getSlot(j).mayPickup(p)&&fits(menu,n,menu.getSlot(j).getItem()));
  if(mode==Mode.OFF||!available)return false;
  if(i<0){
   if(mode==Mode.SMART)mc.gui.hud.setOverlayMessage(snowrain.ui.RavenWidget.LOOT.mark(Component.literal("NIC | No eligible stack fits")),false);
   return mode==Mode.SMART;
  }
  mc.gameMode.handleContainerInput(menu.containerId,i,0,ContainerInput.QUICK_MOVE,p);
  return true;
 }
 public static boolean intercept(int key,int mods,boolean carrying,double x,double y,int width,int height,int rows){
  if(mode!=Mode.SMART||!available||key!=button||carrying)return false;
  if(key!=InputConstants.MOUSE_BUTTON_LEFT)return true;
  if((mods&InputConstants.MOD_CONTROL)!=0)return false; // allow vanilla slot clicks
  int left=(width-176)/2,top=(height-114-18*rows)/2;
  return (mods&(InputConstants.MOD_SHIFT|InputConstants.MOD_ALT|InputConstants.MOD_SUPER))==0&&x>=left&&x<left+176&&y>=top&&y<top+18+rows*18;
 }
 static void register(){
  ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->{
   if(!(screen instanceof ContainerScreen chest)||mode==Mode.OFF||!available||!Chests.active())return;
   if(mode==Mode.SMART){
   int[] consumed={-1};
   ScreenMouseEvents.allowMouseClick(screen).register((s,e)->{
    if(!Chests.active()||!intercept(e.button(),e.modifiers(),!chest.getMenu().getCarried().isEmpty(),e.x(),e.y(),s.width,s.height,chest.getMenu().getRowCount()))return true;
    if(!take(mc,chest))return true;
    consumed[0]=e.button();return false;
   });
   ScreenMouseEvents.allowMouseRelease(screen).register((s,e)->{
    if(consumed[0]!=e.button())return true;
    consumed[0]=-1;return false;
   });
    return;
   }
   long[] due={System.nanoTime()+firstDelay*1_000_000L,0};
   ScreenEvents.afterTick(screen).register(s->{
    long now=System.nanoTime();
    if(now-due[0]<0||mode!=Mode.AUTO||!available||!Chests.active()||!mc.isWindowActive()||
      InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)||InputConstants.isKeyDown(InputConstants.KEY_RCONTROL))return;
    if(take(mc,chest)){
     int extra=java.util.concurrent.ThreadLocalRandom.current().nextInt(randomDelay+1);
     // Carry only sub-tick rounding forward. Never burst after a pause.
     long base=due[1]==0?now:Math.max(now-49_000_000L,due[0]);
     due[0]=base+interval(cps,extra);
     due[1]=now;
    }else {due[0]=now+150_000_000L;due[1]=0;}
   });
  });
 }
}
