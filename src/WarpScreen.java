package snowrain.mixin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
abstract class WarpScreen {
 @Inject(method="extractRenderState",at=@At("TAIL"))
 private void nicArtwork(GuiGraphicsExtractor g,int x,int y,float delta,CallbackInfo ci){
  if(snowrain.ui.Cosmetics.hasAddon())snowrain.ui.WarpArt.loading((LevelLoadingScreen)(Object)this,g);
 }
}
