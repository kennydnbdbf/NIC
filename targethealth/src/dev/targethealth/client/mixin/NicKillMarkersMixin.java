package dev.targethealth.client.mixin;

import dev.targethealth.client.Extras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Killswitch for NIC's floor loot markers, which belong to its loot ESP. */
@Mixin(targets = "snowrain.ui.FloorMarkers", remap = false)
abstract class NicKillMarkersMixin {
    @Inject(method = "draw", at = @At("HEAD"), cancellable = true)
    private static void nicx$killMarkers(Minecraft mc, GuiGraphicsExtractor g, float partialTick, CallbackInfo ci) {
        if (Extras.hidden(Extras.killEsp)) ci.cancel();
    }
}
