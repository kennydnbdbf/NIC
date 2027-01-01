package snowrain.mixin;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import snowrain.ui.KuudraHud;
import snowrain.ui.CancelInteractRule;

@Mixin(Minecraft.class)
abstract class CancelInteract {
 @WrapOperation(method="startUseItem",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
 private InteractionResult nicPassBlock(MultiPlayerGameMode game,LocalPlayer player,InteractionHand hand,BlockHitResult hit,Operation<InteractionResult> original){
  if(player!=null&&KuudraHud.cancelInteract()&&CancelInteractRule.matches(player.getMainHandItem().getHoverName().getString(),player.level().getBlockState(hit.getBlockPos()).getBlock()))return InteractionResult.PASS;
  return original.call(game,player,hand,hit);
 }
}
