package snowrain.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.contextualbar.ExperienceBar;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.RavenBars;
@Mixin(ExperienceBar.class)
abstract class Stamina {
 @Inject(method="extractBackground",at=@At("HEAD"),cancellable=true)
 private void nicStamina(GuiGraphicsExtractor g,DeltaTracker delta,CallbackInfo ci){
  var player=Minecraft.getInstance().player;
  if(player==null||!RavenBars.active())return;
  RavenBars.bar(g,false,player.experienceProgress);
  ci.cancel();
 }
}
