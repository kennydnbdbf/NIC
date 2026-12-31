package snowrain.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.network.chat.Component;
@Mixin(net.minecraft.client.gui.components.PlayerTabOverlay.class)
abstract class TabLevel {
 @Inject(method="getNameForDisplay",at=@At("RETURN"),cancellable=true)
 private void nicLevel(net.minecraft.client.multiplayer.PlayerInfo info,CallbackInfoReturnable<Component> ci){
  ci.setReturnValue(snowrain.ui.DeveloperBadge.tab(info,snowrain.ui.Roster.tabName(info,ci.getReturnValue())));
 }
 // Apply after other mods have formatted the visible entry.
 @ModifyArg(method="extractRenderState",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"),index=1,require=0)
 private Component nicFinalTabName(Component row){
  return snowrain.ui.DeveloperBadge.tab(null,row);
 }
}
