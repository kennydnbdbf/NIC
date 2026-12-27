package dev.targethealth.client.mixin;

import dev.targethealth.client.esp.MobHealth;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No vanilla name tag on a mob that has our bar. */
@Mixin(EntityRenderer.class)
abstract class MobNameMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void nicx$noName(Entity e, EntityRenderState state, float partialTick, CallbackInfo ci) {
        if (!MobHealth.hidden(e)) return;
        state.nameTag = null;
        state.scoreText = null;
    }
}
