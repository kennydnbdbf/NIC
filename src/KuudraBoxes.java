package snowrain.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class KuudraBoxes {
 private static final Matrix4f matrix=new Matrix4f();
 private static final Vector3f corner=new Vector3f();
 private static final float[] xs=new float[8],ys=new float[8];
 static void draw(Minecraft m,GuiGraphicsExtractor g,AABB box,int color,int style){
  var camera=m.gameRenderer.mainCamera();
  var eye=camera.position();var front=camera.forwardVector();
  var view=camera.getViewRotationProjectionMatrix(matrix.identity());
  int w=g.guiWidth(),h=g.guiHeight();
  float left=w,right=0,top=h,bottom=0;
  for(int i=0;i<8;i++){
   double x=((i&1)==0?box.minX:box.maxX)-eye.x;
   double y=((i&2)==0?box.minY:box.maxY)-eye.y;
   double z=((i&4)==0?box.minZ:box.maxZ)-eye.z;
   if(x*front.x()+y*front.y()+z*front.z()<.08)return;
   view.transformProject(corner.set((float)x,(float)y,(float)z));
   xs[i]=(1+corner.x)*w*.5f;ys[i]=(1-corner.y)*h*.5f;
   top=Math.min(top,ys[i]);left=Math.min(left,xs[i]);right=Math.max(right,xs[i]);bottom=Math.max(bottom,ys[i]);
  }
  if(left>=right||top>=bottom)return;
  if(style!=1)g.fill((int)left,(int)top,(int)Math.ceil(right),(int)Math.ceil(bottom),0x38000000|(color&0xffffff));
  if(style==0)return;
  var pose=g.pose();
  for(int i=0;i<8;i++)for(int bit=1;bit<=4;bit*=2)if((i&bit)==0){
   float dx=xs[i|bit]-xs[i],dy=ys[i|bit]-ys[i];
   pose.pushMatrix();
   try{pose.translate(xs[i],ys[i]);pose.rotate((float)Math.atan2(dy,dx));g.fill(0,0,(int)Math.round(Math.hypot(dx,dy)),1,color);}
   finally{pose.popMatrix();}
  }
 }
}
