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
 private void nicRend(ClientboundSetEntityDataPacket packet,CallbackInfo ci){KuudraHud.health(packet);}
 @Inject(method="handleSetEquipment",at=@At("TAIL"))
 private void nicEquipment(ClientboundSetEquipmentPacket p,CallbackInfo ci){snowrain.ui.RendSignals.equipment(p);}
 @Inject(method="handleSwingAnimation",at=@At("TAIL"))
 private void nicSwing(ClientboundSwingAnimationPacket p,CallbackInfo ci){
  snowrain.ui.RendSignals.swing(p);
  var m=net.minecraft.client.Minecraft.getInstance();
  if(m.level!=null&&m.level.getEntity(p.entityId()) instanceof net.minecraft.world.entity.player.Player q&&q!=m.player)
   KuudraHud.swing(q,"packet "+p.hand());
 }
 @Inject(method="handleSoundEvent",at=@At("TAIL"))
 private void nicSound(ClientboundSoundPacket p,CallbackInfo ci){snowrain.ui.RendSignals.sound(p);}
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
