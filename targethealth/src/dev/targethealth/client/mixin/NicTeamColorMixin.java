package dev.targethealth.client.mixin;

import dev.targethealth.client.arena.ArenaAlerts;
import dev.targethealth.client.rg.TeammatePanel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snowrain.ui.Targets;

/** NIC asks the scoreboard who is an ally, but Ravengard marks teammates by making them glow. */
@Mixin(value = Targets.class, remap = false)
abstract class NicTeamColorMixin {
    private static final int NPC = 0xFF24FF44; // NIC's green, from before opponents became red

    @Redirect(method = "color", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean nicx$ally(Entity e, Entity self) {
        if (!nicx$real(e) || !(self instanceof LocalPlayer me)) return e.isAlliedTo(self);
        return ArenaAlerts.friend(me, (Player) e) || TeammatePanel.isCertain((Player) e);
    }

    // The last return is the one for living players.
    @Inject(method = "color", at = @At("TAIL"), cancellable = true)
    private static void nicx$npc(Entity e, CallbackInfoReturnable<Integer> cir) {
        if (!nicx$real(e)) cir.setReturnValue(NPC);
    }

    /** Players the server makes up, such as shopkeepers, have another UUID version. */
    private static boolean nicx$real(Entity e) {
        return e instanceof Player && e.getUUID().version() == 4;
    }
}
