package snowrain.ui;
import java.util.*;
import java.util.regex.*;
import java.nio.file.*;
import java.io.*;
import com.google.gson.Gson;

final class RunBook {
 static final String[] tiers={"Unknown","Basic","Hot","Burning","Fiery","Infernal"};
 static final String[] phases={"Supplies","Build","Stun","DPS"};
 static final Pattern ENTER=Pattern.compile("entered Kuudra's Hollow, (Basic|Hot|Burning|Fiery|Infernal) Tier!");
 static final Pattern DELIVERY=Pattern.compile("^(?:\\[[^]]+] )?(\\w{1,16}) recovered one of Elle.s supplies! \\(([1-6])/6\\)$");
 static final Pattern DEATH=Pattern.compile("^(?:☠\\s+(?:\\[[^]]+] )?(\\w{1,16}) (?!disconnected).* and became a ghost\\.|(\\w{1,16}) was FINAL KILLED by Kuudra!)$");
 record Run(long date,int tier,String outcome,long total,long[] splits,List<String> team,Map<String,Integer> deaths,Map<String,Integer> supplies){
  boolean won(){return outcome.equals("Won");}
 }
 record Claim(long date,boolean paid,Map<String,Integer> items,Map<String,Long> prices,long cost,long tax,boolean costKnown){
  long gross(){long sum=0;for(var e:items.entrySet())sum+=prices.getOrDefault(e.getKey(),0L)*e.getValue();return sum;}
  long net(){return gross()-cost-tax;}
  boolean complete(){return !items.isEmpty()&&costKnown&&prices.keySet().containsAll(items.keySet());}
 }
 final List<Run> runs=new ArrayList<>();
 final List<Claim> claims=new ArrayList<>();
 final Map<String,Integer> deaths=new TreeMap<>(),supplies=new TreeMap<>();
 final Set<String> team=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
 final long[] splits=new long[4];
 final long[][] best=new long[6][5],reference=new long[6][4];
 final Gson gson=new Gson();
 final Path folder;
 int tier,phase,delivered;
 long start,step,pbUntil,lastEnd;
 boolean error,carrying,awaiting;
 String self="";
 RunBook(Path path){
  folder=path;
  if(path==null)return;
  read("runs",Run.class,runs);read("claims",Claim.class,claims);
  for(var r:runs)index(r);
 }
 <T> void read(String name,Class<T> type,List<T> list){
  Path p=folder.resolve(name+".jsonl");
  if(!Files.exists(p))return;
  try(var stream=Files.lines(p)){
   stream.forEach(s->{try{
    T t=gson.fromJson(s,type);
    if(t instanceof Run r&&r.tier>=0&&r.tier<6&&r.splits.length==4&&r.team!=null&&r.deaths!=null&&r.supplies!=null&&r.outcome!=null||
       t instanceof Claim c&&c.items!=null&&c.prices!=null)list.add(t);
    else error=true;
   }catch(RuntimeException e){error=true;}});
  }catch(Exception e){error=true;}
 }
 void append(String name,Object row){
  if(folder==null)return;
  try{Files.createDirectories(folder);Files.writeString(folder.resolve(name+".jsonl"),gson.toJson(row)+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);}
  catch(Exception e){error=true;System.err.println("NIC statistics: "+e);}
 }
 void claim(Claim c){claims.add(c);append("claims",c);}
 boolean index(Run r){
  if(!r.won()||r.total<=0)return false;
  long[] record=best[r.tier];
  for(int i=0;i<4;i++)if(r.splits[i]>0&&(record[i]==0||r.splits[i]<record[i]))record[i]=r.splits[i];
  if(record[4]!=0&&record[4]<=r.total)return false;
  record[4]=r.total;reference[r.tier]=r.splits.clone();return true;
 }
 void end(String result,long now){
  if(phase==0)return;
  if(result.equals("Won")&&phase==4)splits[3]=now-step;
  var r=new Run(System.currentTimeMillis(),tier,result,now-start,splits.clone(),List.copyOf(team),Map.copyOf(deaths),Map.copyOf(supplies));
  runs.add(r);append("runs",r);pbUntil=index(r)?now+5000:0;phase=0;lastEnd=now;
 }
 void message(String raw,String user,long now){
  String line=KuudraTiming.clean(raw);
  if(line.contains(" > ")||line.startsWith("From ")||line.startsWith("To "))return;
  var enter=ENTER.matcher(line);
  if(enter.find()){end("Restart",now);awaiting=true;tier=Arrays.asList(tiers).indexOf(enter.group(1));return;}
  int next=KuudraTiming.phaseOf(line);
  if(next==1){
   if(phase!=0&&now-start<4000)return;
   awaiting=false;end("Restart",now);start=step=now;phase=1;pbUntil=0;delivered=0;carrying=false;
   Arrays.fill(splits,0);team.clear();team.add(self=user);supplies.clear();deaths.clear();return;
  }
  if(phase==0){
   if(awaiting&&line.equals("KUUDRA DOWN!")){
    var partial=new Run(System.currentTimeMillis(),tier,"Won",0,new long[4],List.of(user),Map.of(),Map.of());
    runs.add(partial);append("runs",partial);awaiting=false;
   }
   if(line.startsWith("Sending you to ")||line.equals("DEFEAT"))awaiting=false;
   return;
  }
  if(next>phase){if(next==phase+1)splits[phase-1]=now-step;step=now;phase=next;return;}
  if(next==0||line.startsWith("Sending you to ")){
   end(line.equals("KUUDRA DOWN!")?"Won":line.equals("DEFEAT")?"Failed":"Restart",now);return;
  }
  var death=DEATH.matcher(line);
  if(death.matches()){
   String name=death.group(1)==null?death.group(2):death.group(1);
   if(name.equals("You"))name=self;
   team.add(name);deaths.merge(name,1,Integer::sum);
  }
  if(phase!=1)return;
  if(line.equals("You retrieved some of Elle's supplies from the Lava!"))carrying=true;
  if(line.equals("You moved and the Chest slipped out of your hands!"))carrying=false;
  var d=DELIVERY.matcher(line);
  if(d.matches()&&Integer.parseInt(d.group(2))>delivered){
   delivered=Integer.parseInt(d.group(2));String name=d.group(1);
   if(name.equals("You"))name=self;
   team.add(name);supplies.merge(name,1,Integer::sum);
   if(name.equals(self))carrying=false;
  }
 }
}
