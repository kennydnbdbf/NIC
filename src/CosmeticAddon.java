package snowrain.ui;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

public final class CosmeticAddon implements ClientModInitializer {
 static long until;
 public void onInitializeClient(){
  Wearables.register();
  Cosmetics.encounter=()->{
   if(Prefs.kuudraScare&&java.util.concurrent.ThreadLocalRandom.current().nextInt(100)==0)
    until=net.minecraft.util.Util.getMillis()+850;
  };
  var id=net.minecraft.resources.Identifier.fromNamespaceAndPath("snowrainplus","loading/encounter.png");
  net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(id,(g,delta)->{
   long left=until-net.minecraft.util.Util.getMillis();
   if(left<=0||!Prefs.kuudraScare)return;
   int w=g.guiWidth(),h=g.guiHeight();
   double scale=Math.max(w/16.,h/9.)*(1+.16*Math.min(1,(850-left)/160.));
   int x=(int)Math.ceil(16*scale),y=(int)Math.ceil(9*scale);
   g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,id,(w-x)/2,(h-y)/2,0,0,x,y,x,y,(int)Math.min(255,left*2)<<24|0xffffff);
  });
  OutfitSync.register();
  Cosmetics.shop=parent->Minecraft.getInstance().gui.setScreen(new CosmeticScreen(parent));
  Cosmetics.share=()->OutfitSync.compose(Minecraft.getInstance());
 }
}
