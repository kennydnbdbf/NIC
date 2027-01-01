package snowrain.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import snowrain.ui.DeveloperBadge;
@Mixin(net.minecraft.client.renderer.entity.EntityRenderer.class)
abstract class BadgeName {
 @Inject(method="getNameTag",at=@At("RETURN"),cancellable=true)
 private void nicDeveloper(Entity e,CallbackInfoReturnable<Component> ci){
  if(e instanceof Player && DeveloperBadge.IDS.contains(e.getUUID()))
   ci.setReturnValue(DeveloperBadge.decorate(e.getUUID(),ci.getReturnValue()));
 }
}
