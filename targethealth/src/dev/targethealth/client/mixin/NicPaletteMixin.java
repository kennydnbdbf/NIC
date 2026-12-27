package dev.targethealth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Red opponents, and bright purple corpses because those were red. */
@Mixin(targets = "snowrain.ui.Palette", remap = false)
abstract class NicPaletteMixin {
    @ModifyConstant(method = "<clinit>", constant = @Constant(intValue = 0x24FF44))
    private static int nicx$opponent(int green) { return 0xFF3030; }

    @ModifyConstant(method = "<clinit>", constant = @Constant(intValue = 0xFF2323))
    private static int nicx$corpse(int red) { return 0xB000FF; }

    @ModifyConstant(method = "<clinit>", constant = @Constant(stringValue = "Living player"))
    private static String nicx$label(String label) { return "Opponent"; }

    // NIC saved its old defaults, which would hide the new ones. Under a new name, colors chosen from now on stay.
    @Inject(method = "key", at = @At("HEAD"), cancellable = true)
    private void nicx$key(CallbackInfoReturnable<String> cir) {
        String name = ((Enum<?>) (Object) this).name();
        if (name.equals("ALIVE")) cir.setReturnValue("color.OPPONENT");
        else if (name.equals("CORPSE")) cir.setReturnValue("color.DEAD");
    }
}
