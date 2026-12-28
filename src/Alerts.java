package snowrain.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import java.util.Properties;

final class Alerts {
 static boolean enabled=true,sound=true;
 static int hp=6,tone;
 static final String DEFAULT="LOW HEALTH!";
 static String title=DEFAULT;
 static final String[] tones={"Bell","Anvil","XP pickup"};
 static int maximum(){
  var player=Minecraft.getInstance().player;
  return player==null?Math.max(hp,20):Math.max(1,(int)player.getMaxHealth());
 }
 static int number(Properties p,String key,int fallback,int min,int max){
  try{return Math.clamp(Integer.parseInt(p.getProperty(key)),min,max);}
  catch(NumberFormatException e){return fallback;}
 }
 static void load(Properties p){
  enabled=Boolean.parseBoolean(p.getProperty("alert.enabled","true"));
  sound=Boolean.parseBoolean(p.getProperty("alert.sound","true"));
  hp=number(p,"alert.hp",6,1,Integer.MAX_VALUE);
  tone=number(p,"alert.tone",0,0,tones.length-1);
  title=p.getProperty("alert.title",DEFAULT);
  if(title.isBlank()||title.length()>64)title=DEFAULT;
 }
 static void save(Properties p){
  p.setProperty("alert.enabled",""+enabled);p.setProperty("alert.sound",""+sound);
  p.setProperty("alert.hp",""+hp);p.setProperty("alert.tone",""+tone);
  p.setProperty("alert.title",title);
 }
 static float previous=Float.NaN;
 static java.lang.ref.WeakReference<Object> owner=new java.lang.ref.WeakReference<>(null);
 static boolean crossed(float current,int limit){
  boolean fire=previous>=limit&&current<limit;
  previous=current;
  return fire;
 }
 static void tick(Minecraft m){
  var player=m.player;
  if(owner.get()!=player){
   owner=new java.lang.ref.WeakReference<>(player);previous=Float.NaN;
  }
  if(player==null||!enabled||player.isSpectator()){previous=Float.NaN;return;}
  if(!crossed(player.getHealth(),Math.min(hp,maximum())))return;
  if(dev.targethealth.client.Extras.graphics&&dev.targethealth.client.Extras.healthTitle)m.gui.hud.setTitle(snowrain.ui.RavenWidget.LOW.mark(Component.literal(title).withColor(Palette.ALERT.rgb&0xffffff)));
  if(sound)player.playSound(switch(tone){
   case 1->SoundEvents.ANVIL_LAND;case 2->SoundEvents.EXPERIENCE_ORB_PICKUP;default->SoundEvents.BELL_BLOCK;
  },1f,1f);
 }
}
