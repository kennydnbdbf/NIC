package snowrain.mixin;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.Scout;
@Mixin(Camera.class)
abstract class ScoutCamera {
 @Shadow private boolean detached;
 @Shadow protected abstract void setRotation(float yaw,float pitch);
 @Shadow protected abstract void setPosition(Vec3 position);
 @Inject(method="alignWithEntity",at=@At("TAIL"))
 private void nicScout(float partial,CallbackInfo ci){
  if(Scout.active()){
   detached=true;
   setRotation(Scout.yaw,Scout.pitch);
   setPosition(Scout.eye());
  }
 }
}
