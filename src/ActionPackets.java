package snowrain.mixin;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.KuudraActions;

@Mixin(ClientCommonPacketListenerImpl.class)
abstract class ActionPackets {
 @Inject(method="handlePing",at=@At("TAIL"))
 private void nicServerPulse(ClientboundPingPacket packet,CallbackInfo ci){
  if(packet.getId()!=0)KuudraActions.pulse();
 }
 @Inject(method="send",at=@At("TAIL"))
 private void nicCastRod(Packet<?> packet,CallbackInfo ci){
  if(packet instanceof net.minecraft.network.protocol.game.ServerboundPunchPacket||packet instanceof net.minecraft.network.protocol.game.ServerboundAttackPacket)KuudraActions.attackSent();
  if(packet instanceof ServerboundUseItemPacket use&&use.hand()==InteractionHand.MAIN_HAND)KuudraActions.cast();
 }
}
