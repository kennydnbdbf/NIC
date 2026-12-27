package dev.targethealth.client.mixin;

import dev.targethealth.client.gear.SalvageMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NIC's salvage menu in place of the server's, on the same screen. Low priority number: before the other mods' clicks and keys. */
@Mixin(value = AbstractContainerScreen.class, priority = 500)
abstract class SalvageMenuMixin {
    private AbstractContainerScreen<?> nicx$self() { return (AbstractContainerScreen<?>) (Object) this; }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void nicx$salvageDraw(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (SalvageMenu.render(nicx$self(), g, mouseX, mouseY)) ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void nicx$salvageTick(CallbackInfo ci) { SalvageMenu.tick(nicx$self()); }

    @Inject(method = "removed", at = @At("HEAD"))
    private void nicx$salvageClosed(CallbackInfo ci) { SalvageMenu.closed(nicx$self()); }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void nicx$salvageClick(MouseButtonEvent event, boolean twice, CallbackInfoReturnable<Boolean> ci) {
        if (SalvageMenu.click(nicx$self(), event)) ci.setReturnValue(true);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void nicx$salvageRelease(MouseButtonEvent event, CallbackInfoReturnable<Boolean> ci) {
        if (SalvageMenu.active(nicx$self())) ci.setReturnValue(true);
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void nicx$salvageDrag(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> ci) {
        if (SalvageMenu.active(nicx$self())) ci.setReturnValue(true);
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void nicx$salvageScroll(double x, double y, double sideways, double amount, CallbackInfoReturnable<Boolean> ci) {
        if (SalvageMenu.scroll(nicx$self(), amount)) ci.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void nicx$salvageKey(KeyEvent event, CallbackInfoReturnable<Boolean> ci) {
        if (SalvageMenu.key(nicx$self(), event)) ci.setReturnValue(true);
    }
}
