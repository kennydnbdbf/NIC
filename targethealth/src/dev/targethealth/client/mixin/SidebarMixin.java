package dev.targethealth.client.mixin;

import dev.targethealth.client.rg.CustomMap;
import dev.targethealth.client.rg.TeammatePanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Leaves out Ravengard's own minimap and teammate bars while ours are shown. The sidebar draws its title first, then each line. */
@Mixin(Hud.class)
abstract class SidebarMixin {
    @ModifyArg(method = "displayScoreboardSidebar", index = 1, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"))
    private Component nicx$line(Component line) {
        Component shown = CustomMap.replaces(line) ? Component.empty() : TeammatePanel.isShown() ? TeammatePanel.withoutBars(line) : line;
        // ravenutils reads teammates' health and place from the letters while they are laid out, so lay out the original too
        if (shown != line) Minecraft.getInstance().font.prepareText(line.getVisualOrderText(), 0, 0, 0, false, false, 0);
        return shown;
    }
}
