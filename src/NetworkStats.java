package snowrain.mixin;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.Metrics;
@Mixin(ClientPacketListener.class)
abstract class NetworkStats {
 @Inject(method="handleLogin",at=@At("TAIL"))
 private void nicJoin(ClientboundLoginPacket packet,CallbackInfo ci){snowrain.ui.Chests.arrive(packet.commonPlayerSpawnInfo().seed());}
 @Inject(method="handleRespawn",at=@At("TAIL"))
 private void nicWorld(ClientboundRespawnPacket packet,CallbackInfo ci){snowrain.ui.Chests.arrive(packet.commonPlayerSpawnInfo().seed());}
 @Inject(method="handleSetTime",at=@At("TAIL"))
 private void nicClock(ClientboundSetTimePacket packet,CallbackInfo ci){Metrics.time(packet.gameTime());}
 @Inject(method="handlePlayerInfoUpdate",at=@At("TAIL"))
 private void nicLatency(ClientboundPlayerInfoUpdatePacket packet,CallbackInfo ci){Metrics.players(packet);}
}
