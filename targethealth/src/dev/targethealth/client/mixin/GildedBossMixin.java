package dev.targethealth.client.mixin;

import dev.targethealth.client.Extras;
import dev.targethealth.client.hud.GildedBar;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snowrain.ui.NicExtras;

/** Ravengard's red boss bars become gilded. Its blue and purple ones are cast bars and stay as they are. */
@Mixin(BossHealthOverlay.class)
abstract class GildedBossMixin {
    @Unique
    private static final Identifier NICX_SHEET = Identifier.fromNamespaceAndPath("targethealth", "textures/gui/gilded_bossbar.png");
    @Unique
    private static final int NICX_TOP = 21; // where the server's pack puts its own bar

    @Inject(method = "extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V",
            at = @At("HEAD"), cancellable = true)
    private void nicx$gilded(GuiGraphicsExtractor g, int x, int y, BossEvent boss, CallbackInfo ci) {
        if (!Extras.graphics || !Extras.gildedBoss || boss.getColor() != BossEvent.BossBarColor.RED || !NicExtras.inRavengard()) return;
        ci.cancel();
        int width = GildedBar.serverWidth(g.guiWidth());
        snowrain.ui.RavenWidget.BOSS.begin(g,(g.guiWidth()-width)/2,NICX_TOP,width,GildedBar.HEIGHT);
        try {
            GildedBar.paint(new GildedBar.Canvas() {
                @Override
                public void fill(int x0, int y0, int x1, int y1, int argb) { g.fill(x0, y0, x1, y1, argb); }

                @Override
                public void sprite(int sx, int sy, int u, int w) {
                    g.blit(RenderPipelines.GUI_TEXTURED, NICX_SHEET, sx, sy, u, 0, w, GildedBar.HEIGHT, GildedBar.SHEET_W, GildedBar.SHEET_H);
                }
            }, (g.guiWidth() - width) / 2, NICX_TOP, width, boss.getProgress());
        } finally { g.pose().popMatrix(); }
    }
}
