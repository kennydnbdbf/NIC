package snowrain.ui;

import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.phys.Vec3;
import static snowrain.ui.CannonLearning.*;
import static snowrain.ui.TentacleMap.pickupZone;

final class CannonTeam {
 private static final Pattern DROP=Pattern.compile("^(?:\\[[^]]+] )?(\\w{1,16}) dropped Elle's supplies back into the lava! Oops!$");
 private final Map<String,Watch> players=new HashMap<>();
 final Set<Spot> confirmed=new HashSet<>();
 private long sampled;
 private int deliveries;
 private static final class Watch {
  Spot block;
  int giant;
  long since,last;
  double height;
  boolean steady;
 }
 void clear(){confirmed.clear();players.clear();deliveries=0;sampled=0;}
 void sample(Minecraft m,long ms,int layout){
  if(ms-sampled<100)return;
  sampled=ms;
  if(layout==0||m.getConnection()==null){players.clear();return;}
  List<Giant> giants=null;
  for(var p:m.level.players()){
   if(p==m.player||m.getConnection().getPlayerInfo(p.getUUID())==null)continue;
   String name=p.getGameProfile().name();
   if(!p.isAlive()||p.isSpectator()){players.remove(name);continue;}
   double x=p.getX(),y=p.getY(),z=p.getZ();
   int local=layout&pickupZone(x,z);
   if(local==0)continue;
   if(giants==null){
    giants=new ArrayList<>();
    for(var e:m.level.entitiesForRendering())if(e instanceof Giant g&&g.isAlive()&&g.getY()<67&&DoublePearl.skull(g.getMainHandItem()))giants.add(g);
   }
   int carrier=-1;
   double best=36;
   for(var g:giants){
    Vec3 pos=NoPre.supply(g.getX(),g.getZ(),g.getYRot());
    double d=(pos.x-x)*(pos.x-x)+(pos.z-z)*(pos.z-z);
    if(d<best){best=d;carrier=g.getId();}
   }
   Spot block=new Spot(local,(int)Math.floor(x),(int)Math.floor(y-.01),(int)Math.floor(z));
   if(carrier<0)continue;
   if(!block.valid()||!p.onGround()||Math.abs(y*2-Math.rint(y*2))>.04||
      m.level.getBlockState(new net.minecraft.core.BlockPos(block.x(),block.y(),block.z())).isAir()){
    players.remove(name);continue;
   }
   observe(name,ms,block,carrier,y);
  }
  players.values().removeIf(w->ms-w.last>8000||w.block.layout()!=(layout&w.block.zone()));
 }
 void observe(String name,long ms,Spot block,int carrier,double y){
  Watch w=players.computeIfAbsent(name,k->new Watch());
  if(!block.equals(w.block)||w.giant!=carrier||ms-w.last>350||Math.abs(y-w.height)>.025){
   w.block=block;w.giant=carrier;w.height=y;w.since=ms;w.steady=false;
  }
  w.last=ms;
  if(ms-w.since>=3000)w.steady=true;
 }
 void message(String line,long ms,int layout,Run... runs){
  var drop=DROP.matcher(line);
  if(drop.matches()){players.remove(drop.group(1));return;}
  var death=RunBook.DEATH.matcher(line);
  if(death.matches()){players.remove(death.group(1)!=null?death.group(1):death.group(2));return;}
  var hit=RunBook.DELIVERY.matcher(line);
  if(!hit.matches())return;
  int count=Integer.parseInt(hit.group(2));
  if(count<=deliveries)return;
  deliveries=count;
  Watch w=players.remove(hit.group(1));
  if(w!=null&&w.steady&&ms>=w.last&&ms-w.last<=8000&&(layout&w.block.zone())==w.block.layout())
   for(var run:runs)if(run.zone==w.block.zone()&&!run.broken)confirmed.add(w.block);
 }
}
