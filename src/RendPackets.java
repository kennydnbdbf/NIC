package snowrain.mixin;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.RendRecorder;
import snowrain.ui.RendSignals;

@Mixin({Connection.class})
abstract class RendPackets {
   @Inject(
      method = {"sendPacket"},
      at = {@At("HEAD")}
   )
   private void nicRendOutgoing(Packet<?> var1, ChannelFutureListener var2, boolean var3, CallbackInfo var4) {
      RendSignals.outgoing((Connection)(Object)this, var1);
      RendRecorder.outgoing((Connection)(Object)this, var1);
   }

   @Inject(
      method = {"channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V"},
      at = {@At("HEAD")}
   )
   private void nicRendIncoming(ChannelHandlerContext var1, Packet<?> var2, CallbackInfo var3) {
      RendSignals.incoming(var2);
      RendRecorder.incoming((Connection)(Object)this, var2);
   }
}
