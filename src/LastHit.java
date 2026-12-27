package snowrain.ui;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.util.Util;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class LastHit {
 static boolean enabled=true;
 static final Map<UUID,Float> previous=new HashMap<>();
 static Object world;
 static UUID target;
 static long since;
 static float before;
 static String label;
 static boolean waiting,confirmed;

 static float hp(Player p){return p.getHealth()+p.getAbsorptionAmount();}
 static void begin(UUID id,float value,long now,boolean own){
  target=id;before=value;since=now;waiting=true;confirmed=own;label=null;
 }
 static void sample(UUID id,float value,long now){
  if(!waiting||!id.equals(target))return;
  if(now-since>500||value>before){waiting=false;return;}
  if(value<before&&value>=0){
   label=String.format(Locale.ROOT,"Last hit ~%.1f HP",before-value);
   waiting=false;
  }
 }
 public static void damage(Player victim,net.minecraft.world.damagesource.DamageSource source){
  var m=Minecraft.getInstance();
  if(!enabled||m.player==null||victim==m.player||victim.level()!=m.level)return;
  UUID id=victim.getUUID();long now=Util.getMillis();
  if(source.getEntity()!=m.player||source.is(net.minecraft.world.damagesource.DamageTypes.THORNS)){
   if(id.equals(target)&&!confirmed&&now-since<=500){waiting=false;label=null;}
   return;
  }
  if(!confirmed&&id.equals(target)&&now-since<=500&&(waiting||label!=null))confirmed=true;
  else begin(id,previous.getOrDefault(id,hp(victim)),now,true);
  sample(id,hp(victim),now);
 }
 public static String text(UUID id){
  return enabled&&id.equals(target)&&world==Minecraft.getInstance().level?label:null;
 }
 static void register(){
  AttackEntityCallback.EVENT.register((me,level,hand,e,hit)->{
   if(enabled&&level.isClientSide()&&me==Minecraft.getInstance().player&&!me.isSpectator()&&e instanceof Player p&&p!=me)
    begin(p.getUUID(),hp(p),Util.getMillis(),false);
   return InteractionResult.PASS;
  });
  ClientTickEvents.END_CLIENT_TICK.register(m->{
   if(world!=m.level||!enabled){world=m.level;target=null;waiting=false;label=null;previous.clear();}
   if(!enabled||m.level==null)return;
   long now=Util.getMillis();
   previous.clear();
   for(Player p:m.level.players()){
    if(p==m.player)continue;
    float value=hp(p);sample(p.getUUID(),value,now);
    previous.put(p.getUUID(),value);
   }
  });
 }
}
