package snowrain.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class FloorMarkers {
 private static final Matrix4f view=new Matrix4f();
 private static final Vector3f projected=new Vector3f();
 // Draw after the world pass, even if an entity renderer skipped its outline.
 static void draw(Minecraft mc,GuiGraphicsExtractor g,float partial){
  if(!Prefs.floorMarker||Prefs.lootRange==0||!Prefs.floorLoot||!Chests.active()||mc.level==null||mc.player==null||mc.gui.screen() instanceof ContainerScreen)return;
  var camera=mc.gameRenderer.mainCamera();
  var eye=camera.position();var forward=camera.forwardVector();
  var matrix=camera.getViewRotationProjectionMatrix(view.identity());
  int color=Palette.FLOOR.rgb;
  for(var entity:mc.level.entitiesForRendering()){
   if(entity.isRemoved()||!Targets.floor(entity,mc.player))continue;
   var pos=Chests.center(entity);
   if(entity instanceof net.minecraft.world.entity.item.ItemEntity)
    pos=entity.getPosition(partial).add(0,.25,0);
   float dx=(float)(pos.x-eye.x),dy=(float)(pos.y-eye.y),dz=(float)(pos.z-eye.z);
   if(dx*forward.x()+dy*forward.y()+dz*forward.z()<=.05f)continue;
   matrix.transformProject(projected.set(dx,dy,dz));
   if(Math.abs(projected.x)>1||Math.abs(projected.y)>1)continue;
   int x=Math.round((1+projected.x)*g.guiWidth()*.5f);
   int y=Math.round((1-projected.y)*g.guiHeight()*.5f);
   for(int i=-3;i<=3;i++){
    int d=3-Math.abs(i);
    g.fill(x-d-1,y+i,x-d+1,y+i+1,0xdd090910);
    g.fill(x+d,y+i,x+d+2,y+i+1,0xdd090910);
    g.fill(x-d,y+i,x-d+1,y+i+1,color);
    g.fill(x+d,y+i,x+d+1,y+i+1,color);
   }
  }
 }
}
