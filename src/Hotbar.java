package snowrain.mixin;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import snowrain.ui.Prefs;

@Mixin(Hud.class)
abstract class Hotbar {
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

