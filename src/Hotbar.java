package snowrain.mixin;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import snowrain.ui.RavenWidget;
import net.minecraft.client.DeltaTracker;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class Hotbar {
 @Shadow private Component title,subtitle,overlayMessageString;
 @Unique private boolean nicTitleMoved,nicOverlayMoved,nicBarMoved;
 @Inject(method="extractTitle",at=@At("HEAD"))
 private void nicTitleStart(GuiGraphicsExtractor g,DeltaTracker d,CallbackInfo ci){
  nicTitleMoved=RavenWidget.beginNotice(g,title,subtitle,false);
 }
 @Inject(method="extractTitle",at=@At("RETURN"))
 private void nicTitleEnd(GuiGraphicsExtractor g,DeltaTracker d,CallbackInfo ci){
  if(nicTitleMoved)g.pose().popMatrix();
 }
 @Inject(method="extractOverlayMessage",at=@At("HEAD"))
 private void nicOverlayStart(GuiGraphicsExtractor g,DeltaTracker d,CallbackInfo ci){
  nicOverlayMoved=RavenWidget.beginNotice(g,overlayMessageString,null,true);
 }
 @Inject(method="extractOverlayMessage",at=@At("RETURN"))
 private void nicOverlayEnd(GuiGraphicsExtractor g,DeltaTracker d,CallbackInfo ci){
  if(nicOverlayMoved)g.pose().popMatrix();
 }
 @Inject(method="extractItemHotbar",at=@At("HEAD"))
 private void nicBarStart(GuiGraphicsExtractor g,DeltaTracker d,CallbackInfo ci){
  nicBarMoved=RavenWidget.HOTBAR.customized()&&snowrain.ui.RavenBars.active();
  if(nicBarMoved)RavenWidget.HOTBAR.begin(g,g.guiWidth()/2-92,g.guiHeight()-23,184,23);
 }
 @Inject(method="extractItemHotbar",at=@At("RETURN"))
 private void nicBarEnd(GuiGraphicsExtractor g,DeltaTracker d,CallbackInfo ci){
  if(nicBarMoved)g.pose().popMatrix();
 }
 @Inject(method="extractHearts",at=@At("HEAD"),cancellable=true)
 private void nicHealth(GuiGraphicsExtractor g,net.minecraft.world.entity.player.Player player,int a,int b,int c,int d,float max,int value,int prev,int absorb,boolean blink,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
  if(!snowrain.ui.RavenBars.active()||player.getMaxHealth()<=0)return;
  snowrain.ui.RavenBars.bar(g,true,player.getHealth()/player.getMaxHealth());
  ci.cancel();
 }
 @Redirect(method="extractItemHotbar",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",ordinal=0),require=0)
 private void nicPlate(GuiGraphicsExtractor g,RenderPipeline pipe,Identifier id,int x,int y,int w,int h){
  if(!snowrain.ui.RavenBars.active()||w!=182||h!=22){g.blitSprite(pipe,id,x,y,w,h);return;}
  g.fill(x,y,x+w,y+h,0xd0181623);
  g.fill(x+1,y+1,x+w-1,y+h-1,0x985e596b);
  for(int i=1;i<9;i++)g.fill(x+20*i,y+2,x+20*i+1,y+h-2,0xa0211f30);
 }
}

