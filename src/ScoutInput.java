package snowrain.mixin;
import net.minecraft.client.player.*;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(KeyboardInput.class)
abstract class ScoutInput extends ClientInput {
 @Inject(method="tick",at=@At("RETURN"))
 private void nicStopMovement(CallbackInfo ci){
  if(snowrain.ui.Scout.active()){
   keyPresses=new Input(false,false,false,false,false,false,false);
   moveVector=Vec2.ZERO;
  }
 }
}
