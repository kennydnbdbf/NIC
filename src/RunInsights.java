package snowrain.ui;

import java.util.*;
import java.util.function.ToLongFunction;
import java.util.stream.LongStream;
import static snowrain.ui.RunBook.Run;

// These calculations read saved runs only. Never change historical splits or PBs.
final class RunInsights {
 static final long BREAK=30*60_000L;
 record Breakdown(long clears,long restarts,long other,long waiting,boolean incomplete){}
 record Session(List<Run> runs,long start,long end){
  Breakdown breakdown(){
   long clears=0,restarts=0,other=0,waiting=0,last=start;
   boolean incomplete=false;
   for(var r:runs){
    long finish=Math.max(last,r.date());
    long elapsed=finish-last;
    long active=Math.clamp(r.total(),0L,elapsed);
    if(r.total()<=0||r.total()>elapsed)incomplete=true;
    if(r.won())clears+=active;
    else if("Restart".equals(r.outcome()))restarts+=active;
    else other+=active;
    waiting+=elapsed-active;
    last=finish;
   }
   return new Breakdown(clears,restarts,other,waiting,incomplete);
  }
  long duration(){return end-start;}
  int count(String outcome){return (int)runs.stream().filter(r->outcome.equals(r.outcome())).count();}
  int deaths(){return runs.stream().flatMap(r->r.deaths().values().stream()).mapToInt(Integer::intValue).sum();}
 }
 static List<Session> sessions(List<Run> history){
  var groups=new ArrayList<Session>();
  var runs=new ArrayList<Run>();
  long start=0,end=0;
  for(var r:history){
   long began=r.date()-Math.max(0,r.total());
   if(!runs.isEmpty()&&began-end>=BREAK){
    groups.add(new Session(List.copyOf(runs),start,end));runs.clear();
   }
   if(runs.isEmpty())start=began;
   runs.add(r);end=r.date();
  }
  if(!runs.isEmpty())groups.add(new Session(List.copyOf(runs),start,end));
  return groups;
 }
 static boolean timed(Run r){return r.won()&&r.total()>0;}
 static long median(long[] sorted){
  int n=sorted.length;
  return n==0?-1:sorted[(n-1)/2]+(sorted[n/2]-sorted[(n-1)/2])/2;
 }
 static long[] samples(List<Run> runs,ToLongFunction<Run> metric){
  return runs.stream().filter(RunInsights::timed).mapToLong(metric).filter(t->t>=0).sorted().toArray();
 }
 static long[] times(List<Run> runs){return samples(runs,Run::total);}
 static int rate(List<Run> runs){return runs.isEmpty()?0:(int)Math.round(100.0*runs.stream().filter(Run::won).count()/runs.size());}
 static int stable(long[] times){
  if(times.length<3)return -1;
  long median=median(times);
  return (int)Math.round(100.0*Arrays.stream(times).filter(t->Math.abs(t-median)<=5000).count()/times.length);
 }
 record Phase(String name,long actual,long typical,int count,boolean complete){
  boolean comparable(){return complete&&actual>=0&&typical>=0&&count>=3;}
  long delta(){return actual-typical;}
 }
 record Review(List<Phase> phases,long baseline,int wins,Phase slowest,long sixth,int sixthCount){}
 static Review review(List<Run> history,Run current){
  var past=new ArrayList<Run>();
  for(int i=history.size()-1;i>=0&&past.size()<20;i--){
   Run r=history.get(i);
   if(current.tier()>0&&r.date()<current.date()&&r.tier()==current.tier()&&timed(r))past.add(r);
  }
  var phases=new ArrayList<Phase>();
  Phase slowest=null;
  int last=6;
  while(last>=0&&current.splits()[last]<0)last--;
  for(int i=0;i<7;i++){
   final int k=i;
   long[] values=samples(past,r->r.splits()[k]);
   var p=new Phase(RunBook.phases[i],current.splits()[i],median(values),values.length,current.won()||i<last);
   phases.add(p);
   if(p.comparable()&&p.delta()>0&&(slowest==null||p.delta()>slowest.delta()))slowest=p;
  }
  long[] sixth=samples(past,RunInsights::lastSupply);
  return new Review(phases,past.size()>=3?median(times(past)):-1,past.size(),slowest,median(sixth),sixth.length);
 }
 static long lastSupply(Run r){
  return r.deliveries().stream().filter(d->d.number()==6&&!d.approx()).mapToLong(RunBook.Delivery::ms).findFirst().orElse(-1);
 }
 record Chemistry(String name,List<Run> runs,long typical,long without,int otherWins,int score,int winRate,long best){}
 static Map<String,List<Run>> groupRuns(List<Run> history,String self,int tier,boolean teams,List<Run> all){
  var groups=new TreeMap<String,List<Run>>(String.CASE_INSENSITIVE_ORDER);

  for(var r:history){
   if(tier==0||tier!=r.tier()||r.team().size()!=4||!Set.of("Won","Restart","Failed").contains(r.outcome()))continue;
   var names=new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
   names.addAll(r.team());
   if(!names.remove(self)||names.size()!=3)continue;
   if(all!=null)all.add(r);
   if(teams)groups.computeIfAbsent(String.join(", ",names),k->new ArrayList<>()).add(r);
   else for(var n:names)groups.computeIfAbsent(n,k->new ArrayList<>()).add(r);
  }
  return groups;
 }
 static List<Chemistry> chemistry(List<Run> history,String self,int tier,boolean teams){
  var all=new ArrayList<Run>();
  var groups=groupRuns(history,self,tier,teams,all);
  var result=new ArrayList<Chemistry>();
  long[] reference=times(all);
  for(var e:groups.entrySet()){
   var games=e.getValue();var with=new HashSet<>(games);
   long[] others=times(all.stream().filter(r->!with.contains(r)).toList());
   long[] wins=times(games);
   long typical=median(wins);
   int rate=rate(games),score=-1;
   if(wins.length>=3&&others.length>=3){
    double pace=Arrays.stream(reference).mapToDouble(t->t>typical?1:t==typical?.5:0).average().orElse(.5)*100;
    // Equal weight for completion and pace, with five neutral runs to limit small-sample swings.
    score=(int)Math.round(50+((pace+rate)/2-50)*games.size()/(games.size()+5d));
   }
   result.add(new Chemistry(e.getKey(),games,typical,median(others),others.length,score,rate,wins.length==0?-1:wins[0]));
  }
  result.sort(Comparator.comparingInt(Chemistry::score).reversed().thenComparing(c->-c.runs().size()).thenComparing(Chemistry::name));
  return result;
 }

 record Spread(String phase,int samples,long deviation){}
 record Consistency(String name,List<Run> attempts,long[] wins,int steady,long median,long deviation,
                    int restarts,int failed,int deaths,List<Spread> phases){
  int score(){return wins.length<3?-1:(int)Math.round(100d*steady/wins.length);}
  int clears(){return attempts.size()-failed-restarts;}
  long under(long cutoff){return Arrays.stream(wins).filter(t->t<cutoff).count();}
 }
 // Population standard deviation for the observed sample, expressed in milliseconds.
 static long deviation(long[] values){
  if(values.length<3)return -1;
  double avg=Arrays.stream(values).average().orElseThrow();
  return Math.round(Math.sqrt(Arrays.stream(values).mapToDouble(v->(v-avg)*(v-avg)).average().orElseThrow()));
 }
 static List<Consistency> consistency(List<Run> history,String self,int tier,boolean teams){
  var rows=new ArrayList<Consistency>();
  groupRuns(history,self,tier,teams,null).forEach((name,attempts)->{
   long[] wins=times(attempts);
   long typical=median(wins);
   int steady=(int)Arrays.stream(wins).filter(t->Math.abs(t-typical)<=5000).count();
   int restarts=0,failed=0,deaths=0;
   for(var r:attempts){
    if(r.outcome().equals("Restart"))restarts++;
    if(r.outcome().equals("Failed"))failed++;
    for(int count:r.deaths().values())deaths+=count;
   }
   var spreads=new ArrayList<Spread>();
   for(int i=0;i<RunBook.phases.length;i++){
    final int k=i;
    long[] values=samples(attempts,r->r.splits()[k]>0?r.splits()[k]:-1);
    spreads.add(new Spread(RunBook.phases[i],values.length,deviation(values)));
   }
   spreads.sort(Comparator.comparingLong(Spread::deviation).reversed());
   rows.add(new Consistency(name,attempts,wins,steady,typical,deviation(wins),restarts,failed,deaths,spreads));
  });
  rows.sort(Comparator.comparingInt(Consistency::score).reversed().thenComparingInt(c->-c.wins.length)
    .thenComparing(Consistency::name,String.CASE_INSENSITIVE_ORDER));
  return rows;
 }
}
