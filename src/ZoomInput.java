package snowrain.mixin;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.Zoom;
@Mixin(MouseHandler.class)
abstract class ZoomInput {
 @Inject(method="onScroll",at=@At("HEAD"),cancellable=true)
 private void nicScroll(long handle,double dx,double dy,CallbackInfo ci){if(Zoom.wheel(dy))ci.cancel();}
 @ModifyArg(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"),index=0,require=0)
 private double nicHorizontal(double x){return snowrain.ui.Scout.turn(Zoom.scale(x),true);}
 @ModifyArg(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"),index=1,require=0)
 private double nicVertical(double y){return snowrain.ui.Scout.turn(Zoom.scale(y),false);}
}
