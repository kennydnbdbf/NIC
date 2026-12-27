package nic.kuudra;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.ClipContext;
import java.util.*;
import org.joml.*;
import java.lang.Math;

public final class WaypointDraw {
 private static final Matrix4f matrix=new Matrix4f();
 private static final Vector3f projected=new Vector3f();
 private static final float[] xs=new float[8],ys=new float[8];
 private static final Set<Integer> hidden=new HashSet<>();
 private static long check;
 static void clear(){hidden.clear();check=0;}
 private static void edge(GuiGraphicsExtractor g,int i,int j,int color){
  float dx=xs[j]-xs[i],dy=ys[j]-ys[i];
  int len=(int)Math.round(Math.hypot(dx,dy));
  if(len<=0)return;
  var pose=g.pose();pose.pushMatrix();
  try{pose.translate(xs[i],ys[i]);pose.rotate((float)Math.atan2(dy,dx));g.fill(0,0,len,1,color);}
  finally{pose.popMatrix();}
 }
 public static void draw(Minecraft m,GuiGraphicsExtractor g){
  if(m.player==null||m.level==null||m.level!=Waypoints.level||!Waypoints.inArena()||!Waypoints.book.enabled||Waypoints.book.points.isEmpty()||m.gui.screen()!=null)return;
  var camera=m.gameRenderer.mainCamera();var eye=camera.position();var forward=camera.forwardVector();
  var view=camera.getViewRotationProjectionMatrix(matrix.identity());
  long now=System.nanoTime();boolean verify=check==0||now>=check;
  if(verify){check=now+200000000L;hidden.clear();}
  int w=g.guiWidth(),h=g.guiHeight();
  for(var p:Waypoints.book.points.values()){
   double dx=p.x()+.5-eye.x,dy=p.y()+.5-eye.y,dz=p.z()+.5-eye.z;
   double depth=dx*forward.x()+dy*forward.y()+dz*forward.z();
   if(depth<=.05)continue;
   view.transformProject(projected.set((float)dx,(float)dy,(float)dz));
   if(Math.abs(projected.x)>1.05||Math.abs(projected.y)>1.05)continue;
   if(!p.phase()){
    if(verify){
     var hit=m.level.clip(new ClipContext(eye,new Vec3(p.x()+.5,p.y()+.5,p.z()+.5),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,m.player));
     var b=hit.getBlockPos();
     if(hit.getType()!=HitResult.Type.MISS&&(b.getX()!=p.x()||b.getY()!=p.y()||b.getZ()!=p.z()))hidden.add(p.id());else hidden.remove(p.id());
    }
    if(hidden.contains(p.id()))continue;
   }
   float top=h,left=w,right=0,bottom=0;
   boolean valid=true;
   for(int i=0;i<8;i++){
    double ax=dx+((i&1)==0?-.5:.5),ay=dy+((i&2)==0?-.5:.5),az=dz+((i&4)==0?-.5:.5);
    if(ax*forward.x()+ay*forward.y()+az*forward.z()<.08){valid=false;break;}
    view.transformProject(projected.set((float)ax,(float)ay,(float)az));
    xs[i]=(1+projected.x)*w*.5f;ys[i]=(1-projected.y)*h*.5f;
    top=Math.min(top,ys[i]);left=Math.min(left,xs[i]);right=Math.max(right,xs[i]);bottom=Math.max(bottom,ys[i]);
   }
   int color=0xff000000|p.color();
   if(valid){
    if(p.fill())g.fill((int)left,(int)top,(int)Math.ceil(right),(int)Math.ceil(bottom),0x38000000|p.color());
    if(p.outline()||!p.fill())for(int i=0;i<8;i++)for(int bit=1;bit<=4;bit*=2)if((i&bit)==0)edge(g,i,i|bit,color);
   }
  }
 }
}
