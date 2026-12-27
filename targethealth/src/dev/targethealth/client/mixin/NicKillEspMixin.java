package dev.targethealth.client.mixin;

import dev.targethealth.client.Extras;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snowrain.ui.Targets;

/** Killswitch for NIC's own outlines. */
@Mixin(value = Targets.class, remap = false)
abstract class NicKillEspMixin {
    @Inject(method = "color", at = @At("HEAD"), cancellable = true)
    private static void nicx$killEsp(Entity e, CallbackInfoReturnable<Integer> cir) {
        if (Extras.hidden(Extras.killEsp)) cir.setReturnValue(0);
    }
}
