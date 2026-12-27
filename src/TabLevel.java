package snowrain.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.network.chat.Component;
@Mixin(net.minecraft.client.gui.components.PlayerTabOverlay.class)
abstract class TabLevel {
 @Inject(method="getNameForDisplay",at=@At("RETURN"),cancellable=true)
 private void nicLevel(net.minecraft.client.multiplayer.PlayerInfo info,CallbackInfoReturnable<Component> ci){
  ci.setReturnValue(snowrain.ui.Roster.tabName(info,ci.getReturnValue()));
 }
}
