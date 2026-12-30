package snowrain.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snowrain.ui.KuudraHud;

@Mixin({LivingEntity.class})
abstract class OwnSwing {
   @Inject(
      method = {"swing"},
      at = {@At("HEAD")}
   )
   private void nicOwnSwing(InteractionHand var1, SwingAnimation var2, boolean var3, CallbackInfoReturnable<Boolean> var4) {
      if ((Object)this instanceof LocalPlayer var5 && var5 == Minecraft.getInstance().player) {
         KuudraHud.swing(var5, "own " + var1 + (var5.isSwinging() ? " mid_animation" : ""));
      }
   }
}
