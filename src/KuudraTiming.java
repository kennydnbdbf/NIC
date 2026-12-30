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
 long landed,supplyStart,lastFresh=-10000;
 int recovered;
 String supply(String line,long time){
  var hit=RunBook.DELIVERY.matcher(line);
  if(!hit.matches()||supplyStart==0)return null;
  int count=Integer.parseInt(hit.group(2));
  if(count<=recovered)return null;
  recovered=count;
  long ms=time-supplyStart;
  String color=ms<19000?"f":ms<20000?"5":ms<22600?"9":ms<25000?"a":ms<28000?"2":ms<32000?"e":"c";
  return String.format(Locale.ROOT,"%s §arecovered a supply in §%s§l%.2fs §r§8(%d/6)",hit.group(1),color,ms/1000d,count);
 }
 static double healthPercent(float hp,int phase){
  return Math.clamp(phase==4?hp/240d:phase==3?(hp-25000)/750d:hp/1000d,0d,100d);
 }
 boolean fresh(String line,long time){
  if(time-lastFresh<1000||!line.equals("Your Fresh Tools Perk bonus doubles your building speed for the next 10 seconds!"))return false;
  lastFresh=time;return true;
 }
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
}
