package snowrain.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.gui.*;
import dev.targethealth.client.config.HudConfig;
import dev.targethealth.client.core.TargetSnapshot;
import snowrain.ui.RavenWidget;
@Mixin(value=dev.targethealth.client.hud.TargetHealthHud.class,remap=false)
abstract class DamageLabel {
 @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
 private void nicHide(GuiGraphicsExtractor g,net.minecraft.client.DeltaTracker delta,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){if(!dev.targethealth.client.Extras.graphics)ci.cancel();}
 @Inject(method="drawOnScreen",at=@At("HEAD"))
 private static void nicTarget(GuiGraphicsExtractor g,Font f,HudConfig cfg,TargetSnapshot t,float fade,CallbackInfoReturnable<int[]> ci){
  if(t!=null)RavenWidget.TARGET.beginTarget(g,f,cfg,t);
 }
 @Inject(method="drawOnScreen",at=@At("RETURN"))
 private static void nicLabel(GuiGraphicsExtractor g,Font f,HudConfig cfg,TargetSnapshot t,float fade,CallbackInfoReturnable<int[]> ci){
  if(t==null)return;
  g.pose().popMatrix();
  RavenWidget.TARGET.adjustBounds(g,ci.getReturnValue());
  if(net.minecraft.client.Minecraft.getInstance().gui.screen()!=null)return;
  String label=snowrain.ui.LastHit.text(t.id());
  if(label==null)return;
  int[] b=ci.getReturnValue();
  int w=f.width(label),x=Math.clamp(b[0]+(b[2]-w)/2,0,Math.max(0,g.guiWidth()-w));
  int y=b[1]+b[3]+3;
  if(y+10>g.guiHeight())y=Math.max(0,b[1]-12);
  int alpha=Math.clamp(Math.round(255*fade*cfg.opacityPercent/100f),0,255);
  if(alpha>3){
   RavenWidget.HIT.begin(g,x,y,w,10);
   try{g.text(f,label,x,y,(alpha<<24)|0xffbf67,true);}
   finally{g.pose().popMatrix();}
  }
 }
}
