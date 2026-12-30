package snowrain.ui;

import java.util.*;

final class RendTracker {
 static final float MIN=1000;
 static final double WAIT=150;
 private static final double DUPLICATE=3,KEEP=2500;
 private final Map<String,History> players=new HashMap<>();
 private final List<Swing> swings=new ArrayList<>();
 private final List<Double> sounds=new ArrayList<>();
 private final List<Noise> doors=new ArrayList<>(),hurts=new ArrayList<>();
 private record Noise(double at,double x,double y,double z){
  boolean matches(Noise hurt){
   return Math.abs(at-hurt.at)<=45&&Math.abs(x-hurt.x)<=.25&&Math.abs(y-hurt.y)<=.25&&Math.abs(z-hurt.z)<=.25;
  }
 }
 void noise(boolean door,double at,double x,double y,double z){
  if(at<=cutoff-45)return;
  Noise n=new Noise(at,x,y,z);
  if(door){doors.add(n);sound(at);}else hurts.add(n);
  doors.removeIf(q->at-q.at>KEEP);
  hurts.removeIf(q->at-q.at>KEEP);
 }
 private int pairs(double cue,double until){
  // Count each packet at most once, even if a network batch shares a timestamp.
  var used=new java.util.BitSet();
  for(Noise door:doors)if(Math.abs(door.at-cue)<=DUPLICATE&&door.at<=until){
   for(int i=0;i<hurts.size();i++)if(!used.get(i)&&hurts.get(i).at<=until+45&&door.matches(hurts.get(i))){
    used.set(i);break;
   }
  }
  return used.cardinality();
 }
 private final Deque<Drop> drops=new ArrayDeque<>();
 private record Pending(Pull result,String earlier,String later,double until){}
 private Pending pending;
 double chatLimit(){return pending==null?Double.POSITIVE_INFINITY:Math.nextDown(pending.result.at);}
 private void resolve(Pull next){
  if(pending==null)return;
  var first=pending.result;
  // Only infer by exclusion when the later impact independently confirms the later swing.
  if(next!=null&&next.at>first.at&&next.at<=pending.until&&next.drop>1666
     &&next.confidence==Confidence.HIGH&&next.name.equals(pending.later)
     &&swings.stream().noneMatch(q->q.at>pending.result.at&&q.at<=next.at&&!q.name.equals(pending.earlier))){
   first=new Pull(Confidence.LIKELY,pending.earlier,first.drop,first.at,
     first.reason+"; inferred from separate confirmed pull by "+next.name);
  }
  ready.add(first);pending=null;
 }
 private final Deque<Pull> ready=new ArrayDeque<>();
 private float hp=Float.NaN,previous=Float.NaN;
 private double lastHealth=Double.NEGATIVE_INFINITY,rebound=Double.NaN;
 static final double EXTENDED=230;
 private Swing reserved;
 private double reservedCue;
 private double cutoff=Double.NEGATIVE_INFINITY;
 private record Drop(float damage,double at,int window,int ping,boolean visible){}
 private record Swing(String name,String weapon,boolean self,boolean rend,boolean first,
                      boolean fresh,boolean spam,boolean established,double at,double observed){
  boolean bone(){return RendTracker.bone(weapon);}
  boolean inferred(){return observed>at;}
 }
 private record Candidate(Swing swing,int score,double cue){
  boolean matched(){return Double.isFinite(cue);}
  String name(){return swing.name;}
 }
 static boolean bone(String id){return "BONE_BOOMERANG".equals(id)||"STARRED_BONE_BOOMERANG".equals(id);}
 static boolean pulls(String id){return bone(id)||"TERMINATOR".equals(id)||"STARRED_TERMINATOR".equals(id);}

 // Keep click history across damage updates, independently for each player.
 private static final class History {
  String weapon="";
  double since,other=Double.NEGATIVE_INFINITY,last=Double.NEGATIVE_INFINITY;
  boolean used;
  final Deque<Double> recent=new ArrayDeque<>();
  void change(String id,double at){
   if(!weapon.equals(id)){weapon=id;since=at;used=false;}
  }
 }
 void reappeared(){
  // Finish already observed drops before invalidating an entity's baseline.
  finish(Double.POSITIVE_INFINITY);
  hp=previous=Float.NaN;lastHealth=Double.NEGATIVE_INFINITY;rebound=Double.NaN;reserved=null;cutoff=Double.NEGATIVE_INFINITY;
  swings.clear();players.clear();sounds.clear();doors.clear();hurts.clear();
 }
 // Return the original packet time for the optional first-swing announcement.
 double hold(String name,String id,double at){
  History h=players.computeIfAbsent(name,k->new History());
  if(!id.equals(h.weapon)&&!pulls(id))h.other=Double.NEGATIVE_INFINITY;
  h.change(id,at);
  if(!pulls(id))return Double.NaN;
  double original=h.other;
  h.other=Double.NEGATIVE_INFINITY;
  if(h.used||original<=cutoff||at<original||(at-original>EXTENDED||at-original>WAIT&&sounds.stream().noneMatch(t->Math.abs(t-original)<=120)))return Double.NaN;
  return recordSwing(h,name,id,false,false,original,at);
 }
 double swing(String name,String id,boolean rend,boolean self,double at){
  History h=players.computeIfAbsent(name,k->new History());
  if(at<=cutoff||at-h.last<=DUPLICATE)return Double.NaN;
  h.change(id,at);
  h.other=Double.NEGATIVE_INFINITY;
  if(!pulls(id)){
   if(!self)h.other=at;
   return Double.NaN;
  }
  return recordSwing(h,name,id,rend,self,at,at);
 }
 private double recordSwing(History h,String name,String weapon,boolean rend,boolean self,double at,double observed){
  if(at-h.last<=DUPLICATE)return Double.NaN;
  double gap=at-h.last;
  boolean first=!h.used||gap>900;
  h.last=at;h.used=true;
  while(!h.recent.isEmpty()&&at-h.recent.getFirst()>1100)h.recent.removeFirst();
  if(gap>550)h.recent.clear();
  h.recent.addLast(at);
  boolean spam=h.recent.size()>=4||(!first&&h.recent.size()>=3&&gap<=310);
  swings.removeIf(s->at-s.at>KEEP&&drops.isEmpty());
  swings.add(new Swing(name,weapon,self,rend,first,first&&at-h.since<=300,spam,Double.isFinite(gap)||at-h.since>300,at,observed));
  return at;
 }
 void sound(double at){
  if(at<=cutoff)return;
  sounds.removeIf(t->at-t>KEEP&&drops.isEmpty());
  if(sounds.isEmpty()||at-sounds.getLast()>DUPLICATE)sounds.add(at);
 }
 void health(float value,double at,int window,int latency,boolean visible){
  if(!Float.isFinite(value)||value<0||value==1024||value>25000){
   reappeared();return;
  }
  if(at<lastHealth)return;
  // Suppress a transient echo of the preceding health sample.
  if(value>hp&&value<=previous&&previous-hp>=MIN&&value-hp>=MIN&&at-lastHealth<=100&&!Double.isFinite(rebound)){
   previous=value;rebound=at;return;
  }
  if(Double.isFinite(rebound)&&at-rebound>150)hp=previous;
  rebound=Double.NaN;
  lastHealth=at;
  if(value==hp)return;
  previous=hp;
  float delta=hp-value;
  hp=value;
  if(delta>=MIN)drops.add(new Drop(delta,at,window,latency,visible));
 }
 private void finish(double now){
  while(!drops.isEmpty()&&now-drops.peek().at>=WAIT){
   Drop head=drops.peek();
   if(now-head.at<EXTENDED&&(sounds.stream().filter(t->t<=head.at&&head.at-t<=400).count()>1||
      players.values().stream().anyMatch(h->h.other<=head.at&&head.at-h.other<=400&&h.other>cutoff)))break;
   Drop d=drops.remove();
   reserved=null;
   Pull result=d.visible?attribute(d):null;
   if(pending!=null&&pending.result!=result)resolve(result);
   if(result!=null&&(pending==null||pending.result!=result))ready.add(result);
   // A local input may still be travelling to the server when someone else's
   // hit arrives. Allow it one more update, only with a new matching sound.
   swings.removeIf(s->s!=reserved&&s.at<=d.at&&!(result!=null&&s.at>cutoff&&s.self&&s.bone()&&s.first
     &&d.at-s.at<180&&!java.util.Arrays.asList(result.name.split(" \\+ ")).contains(s.name)));
   cutoff=d.at;
   sounds.removeIf(t->t<=d.at&&(reserved==null||t!=reservedCue));
  }
  if(pending!=null&&now>=pending.until+EXTENDED)resolve(null);
 }
 Pull next(double now){finish(now);return ready.poll();}

 // Remote animations and sound arrive together. A local input precedes the
 // server response. Keep those clocks separate; never shift displayed times.
 private static boolean echo(Swing s,double cue){
  return !s.self&&s.at-cue>=-3&&s.at-cue<=16;
 }
 private static boolean weak(Swing s){
  return !s.bone()&&(s.spam||!s.first&&!s.rend);
 }
 private static double residual(Candidate c,Drop d){
  if(c.swing.self&&d.ping<=0)return Double.NaN;
  return Math.abs(c.cue-c.swing.at-(c.swing.self?d.ping:0));
 }
 private Pull attribute(Drop d){
  var relevant=swings.stream().filter(s->s.at<=d.at&&s.observed<=d.at+EXTENDED).toList();
  var cues=sounds.stream().filter(t->t<=d.at&&d.at-t<=450).toList();
  boolean corroborated=!cues.isEmpty()||hurts.stream().anyMatch(h->h.at>cutoff&&h.at>=d.at-350&&h.at<=d.at+100)
    ||sounds.stream().anyMatch(t->t>d.at&&t<=d.at+100&&(drops.isEmpty()||t<drops.peek().at));
  Map<Double,Integer> paired=new HashMap<>();
  for(double cue:cues)paired.put(cue,pairs(cue,d.at));
  // Each remote swing may reserve only its nearest sound. With close pulls,
  // reserving every nearby cue makes a separate local input disappear.
  Map<Swing,Double> remote=new HashMap<>();
  for(Swing q:relevant)if(!q.self){
   for(double t:cues)if(echo(q,t)&&Math.abs(q.at-t)<Math.abs(q.at-remote.getOrDefault(q,Double.POSITIVE_INFINITY)))
    remote.put(q,t);
  }
  Map<String,Candidate> scores=new TreeMap<>();
  double min=d.ping<10?20:Math.max(20,d.ping-70);
  double max=d.ping<10?400:Math.min(800,d.ping+170);
  // A coincident bow animation alone cannot rule out a local Rend bone.
  boolean contested=false;
  if(cues.size()==1&&paired.get(cues.getFirst())==1&&!remote.isEmpty()
     &&remote.keySet().stream().noneMatch(q->q.bone()||q.rend)){
   double t=cues.getFirst();
   contested=relevant.stream().anyMatch(q->q.self&&q.bone()&&q.rend&&q.first&&!q.spam&&q.at>cutoff
     &&t-q.at>=min&&t-q.at<=(d.ping<10?250:max));
  }
  // A burst can begin before the health packet arrives. Evaluate its first
  // clicks in context too, instead of trusting the earliest click by default.
  Map<String,Integer> localBowCount=new HashMap<>();
  for(Swing q:relevant)if(q.self&&!q.bone()&&d.at-q.at<=500)
   localBowCount.merge(q.name,1,Integer::sum);
  boolean competingBurst=relevant.stream().anyMatch(q->q.spam&&d.at-q.at<=d.window);
  for(var s:relevant){
   if(contested&&remote.containsKey(s))continue;
   double age=d.at-s.at;
   double cue=Double.NaN;
   for(double t:cues){
    if(remote.getOrDefault(s,Double.NaN)==t)cue=t;
    if(s.self&&t-s.at>=min&&t-s.at<=max&&(contested||relevant.stream().noneMatch(q->remote.getOrDefault(q,Double.NaN)==t&&!weak(q))))cue=t;
   }
   boolean matched=Double.isFinite(cue);
   if(!matched&&s.self&&s.rend&&s.first&&d.ping>0&&!s.spam){
    for(double t:cues)if(Math.abs(t-s.at-d.ping)<=6&&remote.entrySet().stream()
      .noneMatch(e->e.getValue()==t&&Math.abs(e.getKey().at-t)<=4)){
     cue=t;matched=true;break;
    }
   }
   // A delayed remote animation can trail a paired impact by one tick.
   if(!matched&&!s.self&&s.first&&!s.spam&&cues.size()==1){
    double t=cues.getFirst();
    if(paired.get(t)==1&&s.at>=t&&s.at-t<=60&&remote.isEmpty()
       &&relevant.stream().noneMatch(q->q.self&&q.first&&t-q.at>=min&&t-q.at<=max)) {
     cue=t;matched=true;
    }
   }
   if(!matched&&!corroborated&&!s.established&&!s.inferred()&&!(s.rend&&!s.self)&&!(competingBurst&&s.fresh&&!s.spam))continue;
   if(!matched&&corroborated&&s.first&&!s.spam&&age<=d.window&&s.at>cutoff
      &&cues.size()==1&&relevant.size()==1&&paired.get(cues.getFirst())==1){
    cue=cues.getFirst();matched=true;
   }
   if(!matched&&(age>d.window||s.at<=cutoff))continue;
   if(s.at<=cutoff&&age>max+EXTENDED)continue;
   int score=(s.bone()?2:1)+(s.rend?1:0)+(s.first?2:0)+(s.fresh?1:0)
      +(age<=300?1:0)+(matched?(s.self?4:6):0);
   if(!matched&&!cues.isEmpty()&&s.self&&(!s.bone()||s.at>cues.getLast()&&cues.getFirst()<=s.at-40))score=Math.min(score,4);
   if(weak(s)||s.self&&!s.bone()&&(!s.first||localBowCount.getOrDefault(s.name,0)>=4))
    score=Math.min(score,4);
   if(s.spam&&!s.first)score=Math.min(score,matched?6:3);
   if(!corroborated&&s.bone()&&s.established&&!s.spam&&age<=250)score=Math.max(score,5);
   if(matched&&s.bone()&&paired.getOrDefault(cue,0)>0)score=Math.max(score,7);
   if(s.inferred()&&!matched)score=corroborated&&s.first&&!s.spam?5:Math.min(score,4);
   if(s.inferred()&&s.spam)score=Math.min(score,4);
   // A delayed switch is a second observation beyond the original animation.
   if(s.inferred()&&s.first&&!s.spam&&!matched&&age<=300)
    score=Math.max(score,s.bone()?7:5);
   if(matched&&s.self&&s.rend&&s.first&&d.ping>0&&Math.abs(cue-s.at-d.ping)<=12)
    score+=2;
   var c=new Candidate(s,score,cue);
   scores.merge(s.name,c,(a,b)->a.score>=b.score?a:b);
  }
  // A single paired impact can disambiguate sustained firing. Never
  // promote a burst on an unpaired door sound or a shared remote echo.
  if(cues.size()==1&&paired.getOrDefault(cues.getFirst(),0)==1){
   double impact=cues.getFirst();
   var echoes=scores.values().stream().filter(c->c.matched()&&!c.swing.self).toList();
   var locals=scores.values().stream().filter(c->c.matched()&&c.swing.self&&c.swing.rend).toList();
   Candidate only=echoes.size()==1?echoes.getFirst():echoes.isEmpty()&&locals.size()==1?locals.getFirst():null;
   if(only!=null&&(echoes.isEmpty()||locals.isEmpty())&&only.score<=4&&d.at-impact<=300&&scores.values().stream().noneMatch(c->c.score>=5))
    scores.put(only.name(),new Candidate(only.swing,6,impact));
  }
  var ranked=new ArrayList<>(scores.values());
  ranked.sort(Comparator.comparingInt(Candidate::score).reversed());
  var why=new StringJoiner("; ","sounds="+cues.size()+" ","");
  for(var c:ranked){
   Swing s=c.swing;
   why.add(String.format(Locale.ROOT,"%s=%d(%s %.1fms%s%s%s%s)",c.name(),c.score,s.weapon,d.at-s.at,
    s.inferred()?" delayed-equip":"",s.first?" first":"",s.spam?" burst":"",c.matched()?" sound":""));
  }
  Confidence confidence=Confidence.UNKNOWN;
  String name="Unknown";
  if(!ranked.isEmpty()){
   Candidate top=ranked.getFirst();
   int margin=top.score-(ranked.size()>1?ranked.get(1).score:0);
   var strong=ranked.stream().filter(c->c.matched()&&c.score>=8).toList();
   // Prefer an isolated paired echo to a fresh but unaligned swing.
   if(margin<2&&strong.size()==1&&strong.getFirst()==top&&paired.getOrDefault(top.cue,0)==1
       &&ranked.stream().skip(1).noneMatch(Candidate::matched))margin=2;
   // When two players fit one impact, compare the arrival residuals on
   // their respective clocks. Keep ties unknown, never award joint credit.
   if(strong.size()==2&&strong.get(0).cue==strong.get(1).cue&&paired.getOrDefault(top.cue,0)==1){
    Candidate a=strong.get(0),b=strong.get(1);
    double x=residual(a,d),y=residual(b,d);
    if(Math.min(x,y)<=6&&Math.abs(x-y)>6){
     name=(x<y?a:b).name();confidence=Confidence.LIKELY;
    }
    return new Pull(confidence,name,d.damage,d.at,why.toString());
   }
   // Only distinct sound cues support a joint call. Never split the total
   // into invented individual damage amounts.
   boolean distinct=strong.size()==2&&(strong.get(0).cue!=strong.get(1).cue||
       (paired.getOrDefault(top.cue,0)>=2&&top.swing.bone()&&strong.get(1).swing.bone()));
   if(distinct&&ranked.stream().skip(2).noneMatch(c->c.matched()&&c.score>=strong.get(1).score-1)){
    Candidate other=strong.get(1);
    Candidate early=top.cue<other.cue?top:other,late=early==top?other:top;
    Drop next=drops.peek();
    // Reserve the later cue only if its spacing fits the two health updates.
    if(next!=null&&next.visible&&next.at-d.at<=EXTENDED
       &&swings.stream().noneMatch(q->q.at>d.at&&q.at<=next.at&&!weak(q))
       &&sounds.stream().noneMatch(t->t>d.at&&t<=next.at)){
     if(late.cue>early.cue&&Math.abs((late.cue-early.cue)-(next.at-d.at))<=85){
      reserved=late.swing;reservedCue=late.cue;
      confidence=Confidence.LIKELY;name=early.name();
     }
    }else{
     confidence=Confidence.LIKELY;name=top.name()+" + "+other.name();
    }
   }else if(strong.size()<=1&&margin>=2&&top.score>=5){
    boolean shared=ranked.stream().anyMatch(c->c!=top&&c.cue==top.cue);
    boolean high=!contested&&top.matched()&&paired.getOrDefault(top.cue,0)>0&&top.score>=8&&margin>=3&&!top.swing.inferred()&&!shared;
    confidence=high?Confidence.HIGH:Confidence.LIKELY;
    name=top.name();
   }
  }
  var result=new Pull(confidence,name,d.damage,d.at,why.toString());
  if(pending==null&&confidence==Confidence.UNKNOWN&&d.damage>1666&&ranked.size()==2&&cues.size()==1
     &&relevant.stream().filter(q->q.at>cutoff&&d.at-q.at<=d.window).map(Swing::name).distinct().count()==2){
   Swing a=ranked.getFirst().swing,b=ranked.getLast().swing;
   Swing earlier=a.at<b.at?a:b,later=a.at<b.at?b:a;
   if(earlier.first&&later.first&&!earlier.spam&&!later.spam&&earlier.at>cutoff&&earlier.at<later.at
      &&d.at-earlier.at<=d.window&&Math.abs(earlier.at-cues.getFirst())<=60
      &&(later.rend||later.bone())&&!earlier.inferred()&&!later.inferred())
    pending=new Pending(result,earlier.name,later.name,d.at+300);
  }
  return result;
 }
   static enum Confidence {
      HIGH,
      LIKELY,
      UNKNOWN;
   }

   record Pull(Confidence confidence, String name, float drop, double at, String reason) {
      String message(double seconds) {
         String dot = switch (this.confidence) {
            case HIGH -> "§a●§r ";
            case LIKELY -> "§e●§r ";
            case UNKNOWN -> "§c●§r ";
         };
         String color = this.drop <= 4166.0F ? "§c" : (this.drop <= 7291.0F ? "§e" : "§a");
         return dot
            + this.name
            + (this.confidence == Confidence.LIKELY ? " likely" : "")
            + " pulled for "
            + color
            + String.format(Locale.ROOT, "%.2fM§r", this.drop * 0.0096)
            + (seconds < 0.0 ? "" : String.format(Locale.ROOT, " · %.2fs", seconds));
      }
   }

}
