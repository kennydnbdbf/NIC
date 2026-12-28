package snowrain.mixin;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.KuudraHud;

@Mixin(ClientPacketListener.class)
abstract class KuudraHudPackets {
 @Inject(method="handleSetEntityData",at=@At("TAIL"))
 private void nicRend(ClientboundSetEntityDataPacket packet,CallbackInfo ci){KuudraHud.health(packet.id());}
 @Inject(method="handleUpdateMobEffect",at=@At("TAIL"))
 private void nicBlindness(ClientboundUpdateMobEffectPacket packet,CallbackInfo ci){
  if(packet.getEffect().equals(MobEffects.BLINDNESS))KuudraHud.blind(packet.getEntityId());
 }
 @Inject(method="setTitleText",at=@At("TAIL"))
 private void nicEatenTitle(ClientboundSetTitleTextPacket p,CallbackInfo ci){KuudraHud.countdown(p.text());}
 @Inject(method="setSubtitleText",at=@At("TAIL"))
 private void nicEatenSubtitle(ClientboundSetSubtitleTextPacket p,CallbackInfo ci){KuudraHud.countdown(p.text());}
 @Inject(method="setActionBarText",at=@At("TAIL"))
 private void nicEatenBar(ClientboundSetActionBarTextPacket p,CallbackInfo ci){KuudraHud.countdown(p.text());}
 @Inject(method="handleMovePlayer",at=@At("TAIL"))
 private void nicBelly(ClientboundPlayerPositionPacket p,CallbackInfo ci){KuudraHud.teleport(p.change().position());}
}
