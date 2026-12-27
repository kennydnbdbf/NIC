package snowrain.mixin;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Camera.class)
abstract class ZoomLens {
 @Inject(method="calculateFov",at=@At("RETURN"),cancellable=true)
 private void nicZoom(float partial,CallbackInfoReturnable<Float> ci){
  float base=ci.getReturnValueF(),adjusted=snowrain.ui.Zoom.apply(base);
  if(adjusted!=base)ci.setReturnValue(adjusted);
 }
}
