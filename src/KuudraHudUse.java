package snowrain.mixin;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.KuudraHud;

@Mixin(ClientCommonPacketListenerImpl.class)
abstract class KuudraHudUse {
 @Inject(method="send",at=@At("HEAD"))
 private void nicBonemerang(Packet<?> packet,CallbackInfo ci){
  if(packet instanceof ServerboundUseItemPacket||packet instanceof ServerboundUseItemOnPacket)KuudraHud.throwBone();
 }
 @Inject(method="handlePing",at=@At("TAIL"))
 private void nicServerTick(ClientboundPingPacket p,CallbackInfo ci){
  if(p.getId()!=0)KuudraHud.serverTick();
 }
}
