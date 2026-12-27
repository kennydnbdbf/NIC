package dev.targethealth.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snowrain.ui.NicExtras;
import snowrain.ui.Roster;

@Mixin(value = Roster.class, remap = false)
abstract class NicRosterMixin {
    @Shadow
    static boolean playing(Object level, long now) { throw new AssertionError(); }

    @Inject(method = "active", at = @At("RETURN"), cancellable = true)
    private static void nicx$stay(Minecraft mc, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && NicExtras.showList(mc)) cir.setReturnValue(true);
    }

    /** Lets the on/off key work whenever the list can be up, not only mid-match. */
    @Redirect(method = "lambda$register$2", at = @At(value = "INVOKE", target = "Lsnowrain/ui/Roster;playing(Ljava/lang/Object;J)Z"))
    private static boolean nicx$key(Object level, long now) {
        return playing(level, now) || NicExtras.keepList(Minecraft.getInstance());
    }
}
