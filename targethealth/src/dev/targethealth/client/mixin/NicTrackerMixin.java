package dev.targethealth.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.NicExtras;
import snowrain.ui.PlayerTracker;

@Mixin(value = PlayerTracker.class, remap = false)
abstract class NicTrackerMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void nicx$classLevels(Minecraft mc, CallbackInfo ci) {
        NicExtras.afterRefresh((PlayerTracker) (Object) this);
    }
}
