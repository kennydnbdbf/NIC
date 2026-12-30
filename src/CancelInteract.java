package snowrain.mixin;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.Blocks.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snowrain.ui.KuudraHud;

@Mixin(MultiPlayerGameMode.class)
abstract class CancelInteract {
 @Inject(method="useItemOn",at=@At("HEAD"),cancellable=true)
 private void nicPassBlock(LocalPlayer player,InteractionHand hand,BlockHitResult hit,CallbackInfoReturnable<InteractionResult> ci){
  if(!KuudraHud.cancelInteract()||player==null)return;
  String name=player.getMainHandItem().getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
  if(!name.contains("ender")&&!name.contains("rancher"))return;
  var b=player.level().getBlockState(hit.getBlockPos()).getBlock();
  if(b==COBBLESTONE_WALL||b==OAK_FENCE||b==DARK_OAK_FENCE||b==ACACIA_FENCE||
     b==BIRCH_FENCE||b==JUNGLE_FENCE||b==NETHER_BRICK_FENCE||b==SPRUCE_FENCE||
     b==ACACIA_FENCE_GATE||b==DARK_OAK_FENCE_GATE||b==OAK_FENCE_GATE||
     b==JUNGLE_FENCE_GATE||b==SPRUCE_FENCE_GATE||b==HOPPER)return;
  ci.setReturnValue(InteractionResult.PASS);
 }
}
