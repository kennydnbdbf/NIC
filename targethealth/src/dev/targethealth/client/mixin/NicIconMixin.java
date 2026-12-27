package dev.targethealth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import snowrain.ui.NicExtras;

@Mixin(targets = "snowrain.ui.ClassIcons", remap = false)
abstract class NicIconMixin {
    @ModifyVariable(method = "draw", at = @At("HEAD"), argsOnly = true)
    private static String nicx$iconName(String name) {
        return NicExtras.iconName(name);
    }
}
