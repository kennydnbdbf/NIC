package snowrain.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(net.minecraft.client.multiplayer.MultiPlayerGameMode.class)
abstract class ProfitClick {
 @Inject(method="handleContainerInput",at=@At("HEAD"))
 private void nicProfit(int id,int slot,int button,net.minecraft.world.inventory.ContainerInput type,net.minecraft.world.entity.player.Player player,CallbackInfo ci){
  snowrain.ui.KuudraProfit.click(id,slot);
 }
}
