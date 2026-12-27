package dev.targethealth.client.mixin;

import dev.targethealth.client.Extras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snowrain.ui.Loot;

/** Killswitch for NIC's smart and automatic looting, and the swap when the inventory is full. */
@Mixin(value = Loot.class, remap = false)
abstract class NicKillLootMixin {
    @Inject(method = "take", at = @At("HEAD"), cancellable = true)
    private static void nicx$killTake(Minecraft mc, ContainerScreen screen, CallbackInfoReturnable<Boolean> cir) {
        if (Extras.off(Extras.killLoot)) cir.setReturnValue(false);
    }

    /** Where it would only say that nothing fits. */
    @Inject(method = "take", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;setOverlayMessage(Lnet/minecraft/network/chat/Component;Z)V"), cancellable = true)
    private static void nicx$swap(Minecraft mc, ContainerScreen screen, CallbackInfoReturnable<Boolean> cir) {
        if (snowrain.ui.SwapLoot.start(mc, screen)) cir.setReturnValue(true);
    }

    @Inject(method = "intercept", at = @At("HEAD"), cancellable = true)
    private static void nicx$killClick(CallbackInfoReturnable<Boolean> cir) {
        if (Extras.off(Extras.killLoot)) cir.setReturnValue(false);
    }
}
