package snowrain.ui;

import java.util.*;
import java.nio.file.*;
import java.io.IOException;
import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.phys.AABB;
import static snowrain.ui.TentacleMap.*;

final class SafeSpots {
 private static final TentacleMap map=new TentacleMap();
 private static boolean enabled,diagnostics;
 private static final Path dir=Path.of("config","necroniscool","safespots");
 private static final CannonLearning[] learners={new CannonLearning(dir),new CannonLearning(dir,SHOP),new CannonLearning(dir,SQUARE)};
 private static CannonLearning.Run[] runs;
 private static final CannonTeam team=new CannonTeam();
 private static long elapsed,lastSample,lastFlush;
 private static int pickup=-1;
 private static final StringBuilder rows=new StringBuilder();
 private static Path file;
 private static final ExecutorService writer=Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().name("NIC-safespots").factory());
 static {for(var learner:learners)writer.execute(learner::load);}
 static void settings(Menu m){
  m.add(Menu.P1,"Safespot blocks (WIP)","Shop, Square and X Cannon. Learns from your pickups and teammates’ deliveries across two runs.",enabled,()->enabled=!enabled);
  m.add(Menu.P1,"Safespot diagnostics","Save P1 cube spawns, your path and pickup events locally. Keeps 32 runs.",diagnostics,()->{
   diagnostics=!diagnostics;if(!diagnostics){flush();file=null;}
  });
 }
 static void load(Properties p){
  enabled=Boolean.parseBoolean(p.getProperty("safe.enabled","true"));
  diagnostics=Boolean.parseBoolean(p.getProperty("safe.record","true"));
 }
 static void save(Properties p){
  p.setProperty("safe.enabled",""+enabled);
  p.setProperty("safe.record",""+diagnostics);
 }
 static boolean recording(){return diagnostics&&file!=null;}
 static boolean tracking(){return recording()||enabled;}
 private static int layouts(){
  int mask=0;
  for(var l:learners)if(map.ready(l.zone,elapsed))mask|=map.mask&l.zone;
  return mask;
 }
 static void reset(){
  if(runs!=null){
   int mask=layouts();
   for(int i=0;i<learners.length;i++){
    var learner=learners[i];
    var run=runs[i];
    int layout=mask&run.zone;
    run.wins.removeIf(spot->spot.layout()!=layout);
    if(!run.broken)for(var spot:team.confirmed)if(spot.layout()==layout)run.wins.add(spot);
    writer.execute(()->learner.finish(run));
   }
   runs=null;
  }
  team.clear();
  flush();file=null;map.clear();elapsed=lastSample=lastFlush=0;pickup=-1;
 }
 private static void flush(){
  if(file==null||rows.isEmpty())return;
  var target=file;String data=rows.toString();rows.setLength(0);
  writer.execute(()->{
   try{
    Files.createDirectories(target.getParent());
    if(!Files.exists(target)){
     try(var paths=Files.list(target.getParent())){
      var old=paths.filter(p->p.getFileName().toString().matches("p1-[0-9]+[.]csv")).sorted().toList();
      for(int i=0;i<old.size()-31;i++)Files.deleteIfExists(old.get(i));
     }
    }
    Files.writeString(target,data,StandardOpenOption.CREATE,StandardOpenOption.APPEND);
   }catch(IOException e){System.err.println("NIC safespot recording failed: "+e);}
  });
 }
 private static void log(String event,int id,int size,double x,double y,double z){
  if(!recording())return;
  rows.append(elapsed).append(',').append(event).append(',').append(id).append(',').append(size)
   .append(',').append(x).append(',').append(y).append(',').append(z).append(',').append(map.mask)
   .append(',').append(map.uncertain).append(',').append(pickup).append('\n');
  if(rows.length()>8192)flush();
 }
 static void progress(int n){if(tracking()&&pickup!=n){pickup=n;event("progress");}}
 static void message(String line){
  if(!tracking())return;
  if(runs!=null)team.message(line,elapsed,layouts(),runs);
  if(line.equals("You retrieved some of Elle's supplies from the Lava!"))event("retrieved");
  if(line.equals("You moved and the Chest slipped out of your hands!"))event("dropped");
 }
 private static void event(String kind){
  var p=Minecraft.getInstance().player;
  if(p==null)return;
  if(runs!=null&&map.baseline)for(var run:runs)run.event(kind,elapsed,layouts(),map.uncertain,pickup,p.getX(),p.getY(),p.getZ());
  log(kind,0,0,p.getX(),p.getY(),p.getZ());
 }
 static void tick(Minecraft m,long ms){
  if(!enabled&&!diagnostics){if(map.baseline)reset();return;}
  elapsed=ms;
  if(runs==null){
   long id=System.currentTimeMillis();
   runs=new CannonLearning.Run[learners.length];
   for(int i=0;i<runs.length;i++)runs[i]=new CannonLearning.Run(id,learners[i].zone);
  }
  if(diagnostics&&file==null){
   file=dir.resolve("p1-"+runs[0].id+".csv");
   rows.append("ms,event,id,size,x,y,z,mask,unknownZones,pickupPercent\n");
  }
  if(ms<9000)map.baseline=true;
  boolean sample=ms-lastSample>=200;
  if(ms<=15500||sample){
   for(var entity:m.level.entitiesForRendering())if(entity instanceof MagmaCube c&&c.isAlive()){
    if(map.observe(ms,c.getId(),c.getX(),c.getY(),c.getZ(),c.getSize()))
     log("spawn",c.getId(),c.getSize(),c.getX(),c.getY(),c.getZ());
    else if(sample&&recording()&&c.getSize()!=30)log("cube",c.getId(),c.getSize(),c.getX(),c.getY(),c.getZ());
   }
  }
  team.sample(m,ms,layouts());
  if(sample){
   lastSample=ms;event("position");
   if(ms-lastFlush>=2000){lastFlush=ms;flush();}
  }
 }
 static void draw(Minecraft m,GuiGraphicsExtractor g){
  if(!enabled)return;
  for(var learner:learners)blocks(m,g,learner);
 }
 private static void blocks(Minecraft m,GuiGraphicsExtractor g,CannonLearning learner){
  int zone=learner.zone;
  var known=map.choices(zone,elapsed);
  for(Point p:known)highlight(m,g,p);
  if(map.ready(zone,elapsed))for(Point p:learner.choices(map.mask)){
   if(!known.contains(p))highlight(m,g,p);
  }
 }
 private static void highlight(Minecraft m,GuiGraphicsExtractor g,Point p){
   // Survey points are foot positions. Highlight the supporting block.
   var block=net.minecraft.core.BlockPos.containing(p.x(),p.y()-.01,p.z());
   if(m.level.getBlockState(block).isAir())return;
   KuudraBoxes.draw(m,g,new AABB(block),0xff43ff95,1);
 }
}
