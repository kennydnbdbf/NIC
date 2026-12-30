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
 private record Area(String name,double[] bounds,Route[] waypoints){}
 private record Route(String label,double[] target,double[] standBlock,String trajectoryType,double landingOffsetTicks,double projectionDistance,Integer preSupply,Integer hideForPre){}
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
  ENABLED,FLAT,SKY,DOUBLE_HIGH,STANDS,LABELS,TIMER,NORMAL_SOUND,DOUBLE_SOUND;
  boolean on;
  void row(Menu m,String name,String hint){m.add(Menu.P1,name,hint,on,()->on=!on);}
 }
 private enum Shape {
  CIRCLE("Circle"),CENTER("Circle + dot"),FILLED("Filled"),DOT("Dot"),DIAMOND("Diamond"),SQUARE("Square");
  final String label;
  Shape(String label){this.label=label;}
 }
 private static Shape shape=Shape.CENTER;
 private static int missing,seen;
 private static boolean normalPlayed,doublePlayed,skyPlayed;
 static int pre(String name){
  return switch(name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z]","")){
   case "x"->1;case "xc","xcannon"->2;case "square","sq"->3;
   case "equals","equal","eq"->4;case "slash"->5;case "tri","triangle"->6;case "shop"->7;default->0;
  };
 }
 static void message(String line){
  NoPre.message(line);
  if(line.startsWith("You retrieved some of Elle's supplies")||line.startsWith("You moved and the Chest slipped")){
   first=last=0;return;
  }
  if(!line.startsWith("Party > ")||!line.contains(": "))return;
  String call=line.substring(line.indexOf(": ")+2).strip().toLowerCase(java.util.Locale.ROOT);
  if(!call.startsWith("no "))return;
  int id=pre(call.substring(3));
  if(id!=0)missing=id;
 }
 static int absent(int mask){
  return Integer.bitCount(mask)==6?Integer.numberOfTrailingZeros(254&~mask):0;
 }
 static void tick(Minecraft m,long ms){
  if(enabled()||NoPre.enabled)NoPre.tick(m,ms);
 }
 static void found(String name){missing=pre(name);}
 static void observe(double x,double z){
  for(var a:areas){
   var b=a.bounds;
   if(x>=b[0]&&z>=b[1]&&x<=b[2]&&z<=b[3]){
    int id=pre(a.name);
    if(id>0)seen|=1<<id;
    break;
   }
  }
  if(missing==0)missing=absent(seen);
 }
 private static boolean visible(Route route){
  return (route.preSupply==null||route.preSupply==missing)&&(route.hideForPre==null||route.hideForPre!=missing);
 }
 static boolean enabled(){return Setting.ENABLED.on;}
 static void settings(Menu m){
  m.add(Menu.P1,"No Pre Alert","Detect your pre and call missing supplies in party chat once per run.",NoPre.enabled,()->NoPre.enabled=!NoPre.enabled);
  m.group(Menu.P1,"Pearl waypoints","Pearl waypoints","Show aim points in the current Kuudra supply area.",enabled(),()->{
   Setting.ENABLED.on=!enabled();reset();
  },()->{
   Setting.FLAT.row(m,"Flat pearls","Show low throws to supply piles.");
   Setting.SKY.row(m,"Sky pearls","Show high throws at Shop and X Cannon.");
   Setting.DOUBLE_HIGH.row(m,"Double pearls","Show high throws to the second supply.");
   Setting.STANDS.row(m,"Pearl stand blocks","Outline the suggested starting blocks.");
   Setting.LABELS.row(m,"Pearl destinations","Label each aim marker with its destination.");
   m.add(Menu.P1,"Pearl marker","Cycle the shape of the pearl aim point.",shape.label,()->shape=Shape.values()[(shape.ordinal()+1)%Shape.values().length]);
   m.color(Menu.P1,Palette.PEARL);m.color(Menu.P1,Palette.DOUBLE);m.color(Menu.P1,Palette.READY);
   Setting.NORMAL_SOUND.row(m,"Normal throw sound","Pling once when the normal or sky throw is ready.");
   Setting.DOUBLE_SOUND.row(m,"Double throw sound","Pling when the second supply throw is ready.");
   Setting.TIMER.row(m,"Pearl throw timer","Estimate when to throw from observed supply pickup speed.");
  });
 }
 static void load(Properties p){
  NoPre.enabled=Boolean.parseBoolean(p.getProperty("kuudra.noPre","false"));
  try{shape=Shape.valueOf(p.getProperty("kuudra.pearlRoutes.shape","CENTER"));}catch(IllegalArgumentException ex){shape=Shape.CENTER;}
  for(var s:Setting.values())s.on=Boolean.parseBoolean(p.getProperty("kuudra.pearlRoutes."+s,s==Setting.ENABLED?"false":"true"));
 }
 static void save(Properties p){
  p.setProperty("kuudra.noPre",""+NoPre.enabled);
  p.setProperty("kuudra.pearlRoutes.shape",shape.name());
  for(var s:Setting.values())p.setProperty("kuudra.pearlRoutes."+s,""+s.on);
 }
 private static long first,last;
 private static int start,percent;
 static void reset(){first=last=0;start=percent=missing=seen=0;NoPre.reset();normalPlayed=doublePlayed=skyPlayed=false;}
 static void progress(int n){
  if(n<0||n>100)return;
  long now=System.nanoTime();
  if(last==0||n<percent||now-last>1200000000L){first=now;start=n;normalPlayed=doublePlayed=skyPlayed=false;}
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
    if(!visible(route))continue;
    var s=route.standBlock;
    if(s!=null&&Setting.STANDS.on)KuudraBoxes.draw(m,g,new AABB(s[0],s[1],s[2],s[0]+1,s[1]+1,s[2]+1),Palette.PEARL.rgb,1);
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
  // Sky is an alternative to the flat throw. Cue it only when aiming up.
  boolean skyAim=m.player.getXRot()<=-45;
  boolean second=route.trajectoryType.equals("DOUBLE_HIGH");
  int color=second?Palette.DOUBLE.rgb:Palette.PEARL.rgb;
  boolean sound=second?Setting.DOUBLE_SOUND.on:Setting.NORMAL_SOUND.on;
  String time=null;
  long now=System.nanoTime();
  if(!second&&Setting.SKY.on&&(route.label.startsWith("Shop - ")||route.label.startsWith("X Cannon - ")))
   sound&=high==skyAim||!Setting.FLAT.on;
  if((Setting.TIMER.on||sound)&&percent<100&&percent-start>=10&&last>first&&now-last<750000000L){
   double ms=(last-first)/1e6*(100-percent)/(percent-start)-(now-last)/1e6+50*(route.landingOffsetTicks-aim.ticks());
   if(ms<=0){
    color=Palette.READY.rgb;
    if(sound&&(ms>=-250||percent<=17)&&!(second?doublePlayed:high?skyPlayed:normalPlayed)){
     if(second)doublePlayed=true;else if(high)skyPlayed=true;else normalPlayed=true;
     m.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(),1.3f,1.6f);
    }
   }
   time=ms<=0?"READY":Math.round(ms)+" ms";
  }
  var camera=m.gameRenderer.mainCamera();
  double d=route.projectionDistance;
  var delta=eye.add(aim.x()*d,aim.y()*d,aim.z()*d).subtract(camera.position());
  var front=camera.forwardVector();
  if(delta.x*front.x()+delta.y*front.y()+delta.z*front.z()<=.05)return;
  camera.getViewRotationProjectionMatrix(matrix.identity()).transformProject(screen.set((float)delta.x,(float)delta.y,(float)delta.z));
  if(Math.abs(screen.x)>1||Math.abs(screen.y)>1)return;
  int x=Math.round((1+screen.x)*g.guiWidth()/2),y=Math.round((1-screen.y)*g.guiHeight()/2);
  if(Setting.TIMER.on&&time!=null)g.text(m.font,time,x-m.font.width(time)/2,y+7,color,true);
  for(int row=-4;row<=4;row++){
   int h=Math.abs(row);
   int width=switch(shape){
    case SQUARE->4;case DIAMOND->4-h;case DOT->h<=1?1:-1;
    default->(int)Math.round(Math.sqrt(16-h*h));
   };
   if(width<0)continue;
   if(shape==Shape.FILLED||shape==Shape.DOT||h==4){
    if(h==4&&shape!=Shape.DIAMOND&&shape!=Shape.SQUARE)width=1;
    g.fill(x-width,y+row,x+width+1,y+row+1,color);
   }else{
    g.fill(x-width,y+row,x-width+1,y+row+1,color);
    g.fill(x+width,y+row,x+width+1,y+row+1,color);
   }
  }
  if(shape==Shape.CENTER)g.fill(x-1,y-1,x+2,y+2,color);
  if(Setting.LABELS.on){
   String label=route.label.substring(route.label.indexOf(" - ")+3);
   g.text(m.font,label,x-m.font.width(label)/2,y-14,color,true);
  }
 }
}
