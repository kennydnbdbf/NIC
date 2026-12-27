package snowrain.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
@Mixin(LivingEntity.class)
abstract class DamageEvent {
 @Inject(method="handleDamageEvent",at=@At("HEAD"))
 private void nicDamage(DamageSource source,CallbackInfo ci){
  if((Object)this instanceof Player p&&p.level().isClientSide())snowrain.ui.LastHit.damage(p,source);
 }
}
