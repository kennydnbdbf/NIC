package dev.targethealth.client.mixin;

import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snowrain.ui.Menu;
import snowrain.ui.NicExtras;

/** Adds our rows to /nic, and teaches its slider and key capture about them. */
@Mixin(value = Menu.class, remap = false)
abstract class NicMenuMixin {
    @Shadow
    boolean dirty;

    @Inject(method = "ravengard", at = @At(value = "INVOKE", ordinal = 1, shift = At.Shift.AFTER,
            target = "Lsnowrain/ui/Menu;group(ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Boolean;Ljava/lang/Runnable;Ljava/lang/Runnable;)V"))
    private void nicx$esp(CallbackInfo ci) { NicExtras.esp((Menu) (Object) this); }

    @Inject(method = "ravengard", at = @At("TAIL"))
    private void nicx$rest(CallbackInfo ci) { NicExtras.rest((Menu) (Object) this); }

    @Inject(method = "slider", at = @At("HEAD"), cancellable = true)
    private void nicx$slider(String title, CallbackInfoReturnable<Boolean> cir) {
        if (NicExtras.slider(title)) cir.setReturnValue(true);
    }

    @Inject(method = "min", at = @At("HEAD"), cancellable = true)
    private void nicx$min(String title, CallbackInfoReturnable<Integer> cir) {
        if (NicExtras.slider(title)) cir.setReturnValue(NicExtras.min(title));
    }

    @Inject(method = "max", at = @At("HEAD"), cancellable = true)
    private void nicx$max(String title, CallbackInfoReturnable<Integer> cir) {
        if (NicExtras.slider(title)) cir.setReturnValue(NicExtras.max(title));
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void nicx$key(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (NicExtras.capture((Menu) (Object) this, event.key())) cir.setReturnValue(true);
    }

    @Inject(method = "current", at = @At("HEAD"), cancellable = true)
    private void nicx$current(String title, CallbackInfoReturnable<Integer> cir) {
        if (NicExtras.slider(title)) cir.setReturnValue(NicExtras.value(title));
    }

    @Inject(method = "updateSlider", at = @At("HEAD"), cancellable = true)
    private void nicx$update(String title, int value, CallbackInfo ci) {
        if (!NicExtras.slider(title)) return;
        NicExtras.set(title, value);
        dirty = true;
        ci.cancel();
    }
}
