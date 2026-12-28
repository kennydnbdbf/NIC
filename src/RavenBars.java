package snowrain.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
public final class RavenBars {
 public static boolean active(){return dev.targethealth.client.Extras.graphics&&Prefs.align&&Chests.active();}
 public static int pixels(float fraction){
  return Math.round(178*Math.clamp(fraction,0f,1f));
 }
 public static void bar(GuiGraphicsExtractor g,boolean health,float fraction){
  int x=g.guiWidth()/2-91,y=g.guiHeight()-(health?48:35);
  int width=pixels(fraction);
  (health?RavenWidget.HEALTH:RavenWidget.STAMINA).begin(g,x,y,182,12);
  try{
   g.fill(x,y,x+182,y+12,0xff191522);
   g.fill(x+1,y+1,x+181,y+11,health?0xff542434:0xff153e30);
   if(width>0){
    g.fill(x+2,y+2,x+2+width,y+10,health?0xffb52e46:0xff28874c);
    g.fill(x+2,y+2,x+2+width,y+3,health?0xffff7581:0xff8ee493);
   }
  }finally{g.pose().popMatrix();}
 }
}
