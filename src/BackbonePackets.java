package snowrain.mixin;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.KuudraHud;

@Mixin(Connection.class)
abstract class BackbonePackets {
 @Inject(method="sendPacket",at=@At("HEAD"))
 private void nicBoneUse(Packet<?> packet,ChannelFutureListener listener,boolean flush,CallbackInfo ci){
  if(packet instanceof ServerboundUseItemPacket||packet instanceof ServerboundUseItemOnPacket)
   KuudraHud.throwBone((Connection)(Object)this);
 }
 @Inject(method="channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",at=@At("HEAD"))
 private void nicBonePulse(ChannelHandlerContext context,Packet<?> packet,CallbackInfo ci){
  if(packet instanceof ClientboundPingPacket ping&&ping.getId()!=0)KuudraHud.bonePulse((Connection)(Object)this);
 }
}
