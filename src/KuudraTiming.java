package snowrain.ui;
import java.util.*;
import java.util.regex.Pattern;

// One state per client level. Durations below use server pings, not local FPS or TPS estimates.
final class KuudraTiming {
 static final Pattern CODES=Pattern.compile("§.");
 static String clean(String s){return CODES.matcher(s).replaceAll("").strip();}
 static int phaseOf(String raw){
  return switch(clean(raw)){
   case "[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!"->1;
   case "[NPC] Elle: OMG! Great work collecting my supplies!"->2;
   case "[NPC] Elle: Phew! The Ballista is finally ready! It should be strong enough to tank Kuudra's blows now!"->3;
   case "[NPC] Elle: POW! SURELY THAT'S IT! I don't think he has any more in him!"->4;
   case "KUUDRA DOWN!","DEFEAT","[NPC] Elle: Talk with me to begin!"->0;
   default->-1;
  };
 }
 int phase,eaten=-1,eatenTotal=27;
 volatile int bone,rend;
 int boneTotal=22,cooldown;
 long landed;
 float health=24999;
 final Map<String,Long> swings=new TreeMap<>();
 private final Map<Long,Integer> piles=new HashMap<>();
 int build;
 void pile(double x,double z,String label){
  String s=clean(label);
  if(!s.startsWith("PROGRESS:"))return;
  int p=100;
  if(!s.contains("COMPLETE")){
   int i=s.indexOf('%');
   if(i<=9)return;
   try{p=Integer.parseInt(s.substring(9,i).strip());}catch(NumberFormatException e){return;}
  }
  long key=(Math.round(x)<<32)|(Math.round(z)&0xffffffffL);
  if(p<0||p>100||piles.getOrDefault(key,-1)==p)return;
  piles.put(key,p);
  int total=0;
  for(int n:piles.values())total+=n;
  build=Math.min(100,total/6);
 }
 synchronized void startBone(boolean joy){
  if(cooldown>0)return;
  cooldown=32;bone=boneTotal=joy?24:22;rend=0;
 }
 synchronized boolean boneTick(){
  if(cooldown>0)cooldown--;
  if(rend>0)rend--;
  if(bone==0||--bone!=0)return false;
  rend=20;return true;
 }
 String pull(float hp,long now,int window){
  if(hp>25000||hp<0)return null;
  float drop=health-hp;health=hp;
  if(drop<=1666)return null;
  var names=new StringJoiner(" and ").setEmptyValue("Someone");
  swings.forEach((name,when)->{if(now-when<=window)names.add(name);});
  swings.clear();
  String time=landed==0?"?":String.format(Locale.ROOT,"%.2fs",(now-landed)/1000d);
  String color=drop<=4166?"§c":drop<=7291?"§e":"§a";
  return String.format(Locale.ROOT,"Rend · %s  %s%.2fM§r  %s",names,color,drop*.0096,time);
 }
}
