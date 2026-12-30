package snowrain.mixin;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.KuudraActions;

@Mixin(ClientPacketListener.class)
abstract class ActionProgress {
 @Inject(method="setActionBarText",at=@At("TAIL"))
 private void nicCrateBar(ClientboundSetActionBarTextPacket p,CallbackInfo ci){KuudraActions.progress(p.text());snowrain.ui.KuudraHud.pearlProgress(p.text());}
 @Inject(method="setTitleText",at=@At("TAIL"))
 private void nicCrateTitle(ClientboundSetTitleTextPacket p,CallbackInfo ci){KuudraActions.progress(p.text());snowrain.ui.KuudraHud.pearlProgress(p.text());}
 @Inject(method="setSubtitleText",at=@At("TAIL"))
 private void nicCrateSubtitle(ClientboundSetSubtitleTextPacket p,CallbackInfo ci){KuudraActions.progress(p.text());snowrain.ui.KuudraHud.pearlProgress(p.text());}
}
