package snowrain.ui;

import com.google.gson.Gson;
import java.io.*;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class PearlRoutes {
 private record Data(Area[] areas){}
 private record Area(double[] bounds,Route[] waypoints){}
 private record Route(String label,double[] target,double[] standBlock,String trajectoryType,double landingOffsetTicks,double projectionDistance){}
 private static final Area[] areas=read();
 private static Area[] read(){
  try(var stream=PearlRoutes.class.getResourceAsStream("/assets/snowrainplus/pearl_routes.json")){
   if(stream==null)throw new IOException("Missing pearl routes");
   return new Gson().fromJson(new InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8),Data.class).areas;
  }catch(Exception e){
   System.err.println("NIC pearl routes: "+e);return new Area[0];
  }
 }
 private enum Setting {
  ENABLED,FLAT,SKY,DOUBLE_HIGH,STANDS,LABELS,TIMER;
  boolean on;
  void row(Menu m,String name,String hint){m.add(Menu.P1,name,hint,on,()->on=!on);}
 }
 static boolean enabled(){return Setting.ENABLED.on;}
 static void settings(Menu m){
  m.group(Menu.P1,"Pearl waypoints","Pearl waypoints","Show aim points in the current Kuudra supply area.",enabled(),()->{
   Setting.ENABLED.on=!enabled();reset();
  },()->{
   Setting.FLAT.row(m,"Flat pearls","Show low throws to supply piles.");
   Setting.SKY.row(m,"Sky pearls","Show high throws at Shop and X Cannon.");
   Setting.DOUBLE_HIGH.row(m,"Double pearls","Show high throws to the second supply.");
   Setting.STANDS.row(m,"Pearl stand blocks","Outline the suggested starting blocks.");
   Setting.LABELS.row(m,"Pearl destinations","Label each aim marker with its destination.");
   Setting.TIMER.row(m,"Pearl throw timer","Estimate when to throw from observed supply pickup speed.");
  });
 }
 static void load(Properties p){
  for(var s:Setting.values())s.on=Boolean.parseBoolean(p.getProperty("kuudra.pearlRoutes."+s,s==Setting.ENABLED?"false":"true"));
 }
 static void save(Properties p){
  for(var s:Setting.values())p.setProperty("kuudra.pearlRoutes."+s,""+s.on);
 }
 private static long first,last;
 private static int start,percent;
 static void reset(){first=last=0;start=percent=0;}
 static void progress(int n){
  if(n<0||n>100)return;
  long now=System.nanoTime();
  if(last==0||n<percent||now-last>1200000000L){first=now;start=n;}
  if(n!=percent||last==0)last=now;
  percent=n;
 }
 private static final Matrix4f matrix=new Matrix4f();
 private static final Vector3f screen=new Vector3f();
 static void draw(Minecraft m,GuiGraphicsExtractor g){
  if(!enabled())return;
  var pos=m.player.position();
  for(var area:areas){
   var b=area.bounds;
   if(pos.x<b[0]||pos.z<b[1]||pos.x>b[2]||pos.z>b[3])continue;
   for(var route:area.waypoints){
    var s=route.standBlock;
    if(s!=null&&Setting.STANDS.on)KuudraBoxes.draw(m,g,new AABB(s[0],s[1],s[2],s[0]+1,s[1]+1,s[2]+1),0xff60ecff,1);
    if(!route.label.isEmpty()&&Setting.valueOf(route.trajectoryType).on)marker(m,g,route);
   }
   break;
  }
 }
 private static void marker(Minecraft m,GuiGraphicsExtractor g,Route route){
  var pos=m.player.position();var eye=m.player.getEyePosition();
  var target=route.target;
  boolean high=!route.trajectoryType.equals("FLAT");
  var aim=PearlArc.solve(target[0]-pos.x,target[1]-(high?eye.y-.1:pos.y+1.5),target[2]-pos.z,high);
  if(aim==null)return;
  var camera=m.gameRenderer.mainCamera();
  double d=route.projectionDistance;
  var delta=eye.add(aim.x()*d,aim.y()*d,aim.z()*d).subtract(camera.position());
  var front=camera.forwardVector();
  if(delta.x*front.x()+delta.y*front.y()+delta.z*front.z()<=.05)return;
  camera.getViewRotationProjectionMatrix(matrix.identity()).transformProject(screen.set((float)delta.x,(float)delta.y,(float)delta.z));
  if(Math.abs(screen.x)>1||Math.abs(screen.y)>1)return;
  int x=Math.round((1+screen.x)*g.guiWidth()/2),y=Math.round((1-screen.y)*g.guiHeight()/2);
  int color=high?0xffffbc54:0xff60ecff;
  long now=System.nanoTime();
  if(Setting.TIMER.on&&percent-start>=10&&last>first&&now-last<1000000000L){
   double ms=(last-first)/1e6*(100-percent)/(percent-start)-(now-last)/1e6+50*(route.landingOffsetTicks-aim.ticks());
   if(ms<=0)color=0xff55ff55;
   String time=ms<=0?"READY":Math.round(ms)+" ms";
   g.text(m.font,time,x-m.font.width(time)/2,y+7,color,true);
  }
  g.fill(x-3,y-3,x+4,y-2,color);g.fill(x-3,y+3,x+4,y+4,color);
  g.fill(x-3,y-2,x-2,y+3,color);g.fill(x+3,y-2,x+4,y+3,color);
  if(Setting.LABELS.on){
   String label=route.label.substring(route.label.indexOf(" - ")+3);
   g.text(m.font,label,x-m.font.width(label)/2,y-14,color,true);
  }
 }
}
