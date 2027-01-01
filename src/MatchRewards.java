package snowrain.ui;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import static snowrain.ui.Bounties.Goal.*;
import java.util.regex.Pattern;

// Separate from the HUD and saved stats. A single match can emit several result lines.
final class MatchRewards {
 static final MatchRewards KUUDRA=new MatchRewards("kuudra:",10);
 static final MatchRewards RAVEN=new MatchRewards("raven:",50);
 private static final Pattern KILL=Pattern.compile("([A-Za-z0-9_]{1,16}) was defeated by ([A-Za-z0-9_]{1,16})!");
 private final HashMap<String,Long> kills=new HashMap<>();
 private boolean defeated;
 private int streak;
 private long lastDeath;
 private final String prefix;
 private final int amount;
 private WeakReference<Object> level=new WeakReference<>(null);
 private long started;

 private MatchRewards(String prefix,int amount){this.prefix=prefix;this.amount=amount;}

 void message(Object world,String line,String self,long now){
  if(world==null)return;
  boolean kuudra=this==KUUDRA;
  if(kuudra?KuudraTiming.phaseOf(line)==1:line.equals("The game starts in 1 second!")){
   if(level.get()!=world||now-started>=4000){
    level=new WeakReference<>(world);
    started=now;
    kills.clear();
    defeated=false;streak=0;lastDeath=0;
   }
   return;
  }
  if(level.get()!=world)return;
  if(now-started>1_800_000L||line.startsWith("Sending you to ")||
    (kuudra?(line.equals("DEFEAT")||line.equals("[NPC] Elle: Talk with me to begin!")):line.startsWith("The game starts in "))){
   level.clear();
   return;
  }
  if(kuudra&&RunBook.DEATH.matcher(line).matches()){defeated=true;return;}
  // A journal entry or death can precede a revival. Only escape ends scoring.
  if(!kuudra&&line.startsWith(self+" was defeated by ")&&line.endsWith("!")){
   if(lastDeath!=0&&now-lastDeath<2000)return;
   lastDeath=now;streak=0;
   if(!defeated)Cosmetics.payout(prefix+started+":defeat",10,"Defeat");
   defeated=true;
   return;
  }
  if(!kuudra&&line.endsWith("!")){
   var kill=KILL.matcher(line);
   if(kill.matches()&&self.equalsIgnoreCase(kill.group(2))&&!self.equalsIgnoreCase(kill.group(1))){
    String victim=kill.group(1).toLowerCase(java.util.Locale.ROOT);
    Long last=kills.get(victim);
    if(last!=null&&now-last<5000)return;
    kills.put(victim,now);
    int extra=switch(++streak){case 3->30;case 5->75;default->0;};
    Cosmetics.payout(prefix+started+":kill:"+victim+":"+now,10+extra,extra==0?"Kill":streak+"-kill streak",Bounties.Goal.KILL);
    return;
   }
  }
  boolean finished=kuudra?line.equals("KUUDRA DOWN!"):
   line.equals("You have escaped!")||line.startsWith(self+" has escaped with ");
  if(!finished)return;
  level.clear();
  if(kuudra){
   Cosmetics.encounter.run();
   boolean fast=now>started&&now-started<60_000;
   Cosmetics.payout(prefix+started,amount+(fast?15:0)+(defeated?0:5),
     "Kuudra"+(fast?" / sub-60":"")+(defeated?"":" / flawless"),WIN,VICTORY,fast?FAST:null,defeated?null:CLEAN);
  }else Cosmetics.payout(prefix+started,defeated?amount-10:amount+100,
    defeated?"Escape after revival":"Flawless escape",ESCAPE,VICTORY,defeated?null:PERFECT);
 }
}
