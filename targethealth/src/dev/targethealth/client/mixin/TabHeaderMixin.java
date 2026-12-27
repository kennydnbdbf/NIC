package dev.targethealth.client.mixin;

import dev.targethealth.client.rg.TabScreen;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ravengard sends its full map as the text above the player list. */
@Mixin(PlayerTabOverlay.class)
abstract class TabHeaderMixin {
    @Inject(method = "setHeader", at = @At("HEAD"))
    private void nicx$header(Component header, CallbackInfo ci) { TabScreen.header = header; }
}
