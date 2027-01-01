package snowrain.ui;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import static snowrain.ui.TentacleMap.*;

// One vote per P1, keyed by local tentacles and the actual supporting block.
final class CannonLearning {
 record Spot(int layout,int x,int y,int z){
  Point feet(){return new Point(x+.5,y+1,z+.5);}
  String key(){return layout+","+x+","+y+","+z;}
  int zone(){return pickupZone(x,z);}
  boolean valid(){
   return layout>0&&(layout&zone())==layout&&y>=74&&y<=80;
  }
 }
 static final class Run {
  final long id;
  final int zone;
  Spot carried;
  Spot active;
  long start,last;
  double feet;
  int progress,steps;
  boolean broken;
  final Set<Spot> wins=new HashSet<>(),failed=new HashSet<>();
  Run(long id){this(id,XC);}
  Run(long id,int zone){this.id=id;this.zone=zone;}
  void event(String kind,long ms,int mask,int unknown,int n,double x,double y,double z){
   if(kind.equals("dropped")){
    if(carried!=null){failed.add(carried);wins.remove(carried);}carried=active=null;return;
   }
   if(kind.equals("retrieved"))carried=null;
   if((unknown&zone)!=0){wins.clear();active=null;broken=true;return;}
   if(broken||ms<9500)return;
   int layout=mask&zone;
   if(kind.equals("progress")&&n<=11&&(active==null||n<progress||ms-last>900)){
    active=null;
    var spot=new Spot(layout,(int)Math.floor(x),(int)Math.floor(y-.01),(int)Math.floor(z));
    if(!spot.valid()||Math.abs(y*2-Math.rint(y*2))>.04)return;
    active=spot;feet=y;start=last=ms;steps=0;progress=-1;
   }
   if(active==null)return;
   if(layout!=active.layout||ms-last>900||ms<last){active=null;return;}
   if(Math.floor(x)!=active.x||Math.floor(z)!=active.z||Math.floor(y-.01)!=active.y
        ||Math.abs(y-feet)>.025){
    if(progress>=11&&progress<90&&Math.abs(y-feet)>.4)failed.add(active);
    active=null;return;
   }
   if(kind.equals("progress")){
    if(n<progress||n>100){active=null;return;}
    if(n>progress){steps++;progress=n;last=ms;}
   }else if(kind.equals("retrieved")){
    if(progress>=95&&steps>=10&&ms-start>=1500&&ms-start<=10000)wins.add(carried=active);
    active=null;
   }
  }
 }
 private final Path path;
 final int zone;
 private final Properties stats=new Properties();
 private long latest;
 private volatile Map<Integer,List<Point>> shown=Map.of();
 CannonLearning(Path dir){this(dir,XC);}
 CannonLearning(Path dir,int zone){
  this.zone=zone;
  path=dir.resolve((zone==XC?"xc":zone==SHOP?"shop":"square")+"-learning.properties");
 }
 List<Point> choices(int mask){return shown.getOrDefault(mask&zone,List.of());}
 private void publish(){
  Map<Integer,List<Point>> next=new HashMap<>();
  for(String key:stats.stringPropertyNames()){
   if(key.equals("last")||!"2".equals(stats.getProperty(key)))continue;
   try{
    String[] a=key.split(",");
    if(a.length!=4)continue;
    var s=new Spot(Integer.parseInt(a[0]),Integer.parseInt(a[1]),Integer.parseInt(a[2]),Integer.parseInt(a[3]));
    if(s.valid()&&s.zone()==zone)next.computeIfAbsent(s.layout,k->new ArrayList<>()).add(s.feet());
   }catch(NumberFormatException ignored){}
  }
  shown=next;
 }
 private void save() throws IOException{
  stats.setProperty("last",""+latest);
  Files.createDirectories(path.getParent());
  Path tmp=path.resolveSibling(path.getFileName()+".tmp");
  try(var out=Files.newOutputStream(tmp)){stats.store(out,"NIC safespot clean pickup counts");}
  try{Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
  catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
 }
 private boolean apply(Run run){
  if(run.id<=latest)return false;
  latest=run.id;
  for(var s:run.wins)stats.setProperty(s.key(),stats.containsKey(s.key())?"2":"1");
  for(var s:run.failed)stats.remove(s.key());
  return true;
 }
 // Called only on the ordered safespot writer. Rendering reads immutable snapshots.
 void finish(Run run){
  if(!apply(run))return;
  publish();
  try{save();}catch(IOException e){System.err.println("NIC safespot save: "+e);}
 }
 void load(){
  Path dir=path.getParent();
  if(!Files.isDirectory(dir))return;
  try{
   if(Files.exists(path))try(var in=Files.newInputStream(path)){
    stats.load(in);latest=Long.parseLong(stats.getProperty("last","0"));
   }
   long previous=latest;
   try(var files=Files.list(dir)){
    for(var file:files.sorted().toList()){
     String name=file.getFileName().toString();
     if(!name.matches("p1-[0-9]{13}[.]csv"))continue;
     long id=Long.parseLong(name.substring(3,16));
     if(id<=latest)continue;
     Run run=new Run(id,zone);
     var survey=new TentacleMap();
     try(var in=Files.newBufferedReader(file)){
      for(String line;(line=in.readLine())!=null;){
       if(zone==SQUARE&&line.contains(",spawn,")){
        String[] f=line.split(",");
        if(f.length!=10){run.wins.clear();break;}
        survey.observe(Long.parseLong(f[0]),Integer.parseInt(f[2]),Double.parseDouble(f[4]),Double.parseDouble(f[5]),Double.parseDouble(f[6]),Integer.parseInt(f[3]));
        continue;
       }
       if(!line.contains(",progress,")&&!line.contains(",position,")&&!line.contains(",retrieved,")&&!line.contains(",dropped,"))continue;
       String[] a=line.split(",");
       if(a.length!=10){run.wins.clear();break;}
       long ms=Long.parseLong(a[0]);
       if(ms<9000)survey.baseline=true;
       if(!survey.baseline)continue;
       int mask=zone==SQUARE?survey.mask:Integer.parseInt(a[7]);
       if(zone==SQUARE&&!survey.ready(zone,ms))mask=0;
       run.event(a[1],ms,mask,Integer.parseInt(a[8])|survey.uncertain,Integer.parseInt(a[9]),
         Double.parseDouble(a[4]),Double.parseDouble(a[5]),Double.parseDouble(a[6]));
      }
      apply(run);
     }catch(NumberFormatException|IOException e){System.err.println("NIC skipped "+name+": "+e);}
    }
   }
   publish();
   if(previous!=latest)save();
  }catch(IOException|IllegalArgumentException e){System.err.println("NIC safespot load: "+e);}
 }
}
