package dev.targethealth.client.mixin;

import dev.targethealth.client.esp.MobHealth;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No floating name or health text over a mob that has our bar. */
@Mixin(EntityRenderDispatcher.class)
abstract class MobTextMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void nicx$noText(Entity e, Frustum frustum, double x, double y, double z, float partialTick, CallbackInfoReturnable<Boolean> cir) {
        if (e instanceof Display.TextDisplay && MobHealth.hidden(e)) cir.setReturnValue(false);
    }
}
