package snowrain.ui;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;

public final class Chests {
 public static boolean enabled;
 static final int radius=128;
 static boolean active;
 static int delay;
 static WeakReference<Object> world=new WeakReference<>(null);

 static final Identifier SHADER=Identifier.fromNamespaceAndPath("minecraft","shaders/include/ravengard_ui.glsl");
 public static void reset(){world.clear();Opened.reset();Pickup.reset();active=false;delay=0;}
 public static boolean active(){return active;}
 public static void arrive(long seed){Opened.arrive(Minecraft.getInstance(),seed);}
 public static void tick(Minecraft m){
  if(m.level==null||m.player==null){if(active||world.get()!=null)reset();return;}
  if(world.get()!=m.level){reset();world=new WeakReference<>(m.level);}
  if(delay-->0)return;
  delay=9;
  var resources=m.getResourceManager();
  active=resources.getNamespaces().contains("hypixel_ravengard")&&resources.getResource(SHADER).isPresent();
  Opened.world(m);
  if(!active)Opened.reset();
 }
 static Vec3 center(Entity e){
  if(e instanceof Display display&&display.renderState()!=null){
   var tr=display.renderState().transformation().get(1f).translation();
   return e.position().add(tr.x(),tr.y(),tr.z());
  }
  return e.position().add(0,e.getEyeHeight(),0);
 }
 static void register(){Opened.register();}
}
