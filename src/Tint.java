package snowrain.mixin;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(EntityRenderer.class)
abstract class Tint {
 @Inject(method="createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",at=@At("RETURN"))
 private void nicFinalTint(Entity e,float partial,CallbackInfoReturnable<EntityRenderState> ci){
  int color=snowrain.ui.Targets.color(e);
  if(color!=0)ci.getReturnValue().outlineColor=color;
 }
}
