package snowrain.ui;
import java.util.Properties;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;

enum Palette {
 STUN("Stun pod",0x00ffff),TEAM("Teammate",0x45baff),PORTAL("Escape portal",0x38ffcd),FLOOR("Floor loot",0x4ceaff),CHEST("Chest",0xffbf46),ALIVE("Living player",0x24ff44),
 CORPSE("Corpse",0xff2323),ALERT("Health title",0xff3333),PICKUP("Pickup title",0xffcc44),
 ACCENT("Accent",0x53efc7),PAGE("Background",0x0a1823),SIDE("Sidebar",0x08131b),BAR("Header",0x102935),
 PEARL("Normal pearl",0x60ecff),DOUBLE("Double pearl",0xffbc54),READY("Throw now",0x55ff55);
 final String label;
 final int initial;
 int rgb;
 Palette(String label,int color){this.label=label;initial=rgb=color|0xff000000;}
 String hex(){return String.format("#%06X",rgb&0xffffff);}
 String key(){return "color."+name();}
 void load(Properties p){
  String value=p.getProperty(key(),"");
  rgb=value.matches("#[a-fA-F0-9]{6}")?0xff000000|Integer.parseInt(value.substring(1),16):initial;
 }
 void open(Menu parent){net.minecraft.client.Minecraft.getInstance().gui.setScreen(new Picker(parent,this));}
 static final class Picker extends Screen {
  final Menu parent;
  final Palette target;
  Picker(Menu parent,Palette color){
   super(Component.literal(color.label+" color"));this.parent=parent;target=color;
  }
  float hue,sat,brightness;
  EditBox hex;
  int drag;
  boolean syncing;
  static final int[] wheel=new int[128*128];
  static {
   for(int j=-64;j<64;j++)for(int i=-64;i<64;i++){
    double r=Math.sqrt(i*i+j*j)/64;
    if(r<=1)wheel[(j+64)*128+i+64]=java.awt.Color.HSBtoRGB((float)(Math.atan2(j,i)/(2*Math.PI)),(float)r,1);
   }
  }
  void sync(){
   float[] hsv=java.awt.Color.RGBtoHSB(target.rgb>>16&255,target.rgb>>8&255,target.rgb&255,null);
   if(hsv[1]>0)hue=hsv[0];
   sat=hsv[1];brightness=hsv[2];
  }
  protected void init(){
   int x=width/2+40,y=height/2;
   sync();
   hex=addRenderableWidget(new EditBox(font,x,y-28,82,18,Component.literal("Hex color")));
   hex.setMaxLength(7);hex.setValue(target.hex());
   hex.setResponder(v->{if(!syncing&&v.matches("#?[0-9a-fA-F]{6}")){
    target.rgb=0xff000000|Integer.parseInt(v.replace("#",""),16);sync();
   }});
   addRenderableWidget(Button.builder(Component.literal("Reset"),b->{target.rgb=target.initial;sync();hex.setValue(target.hex());}).bounds(x,y+5,82,20).build());
   addRenderableWidget(Button.builder(Component.literal("Done"),b->onClose()).bounds(x,y+32,82,20).build());
  }
  void change(double x,double y){
   double dx=x-width/2+63,dy=y-height/2;
   if(drag==1){hue=(float)(Math.atan2(dy,dx)/(Math.PI*2));sat=(float)Math.min(1,Math.hypot(dx,dy)/64);}
   else brightness=(float)Math.clamp(.5-dy/128,0,1);
   target.rgb=java.awt.Color.HSBtoRGB(hue,sat,brightness);
   syncing=true;hex.setValue(target.hex());syncing=false;
  }
  public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){
   double x=e.x()-width/2,y=e.y()-height/2;
   drag=Math.hypot(x+63,y)<=65?1:x>=9&&x<=28&&Math.abs(y)<=65?2:0;
   if(drag==0)return super.mouseClicked(e,twice);
   setFocused(null);change(e.x(),e.y());return true;
  }
  public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e,double dx,double dy){
   if(drag==0)return super.mouseDragged(e,dx,dy);
   change(e.x(),e.y());return true;
  }
  public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e){drag=0;return super.mouseReleased(e);}
  public void extractRenderState(GuiGraphicsExtractor g,int x,int y,float dt){
   super.extractRenderState(g,x,y,dt);
   int cx=width/2,cy=height/2;
   g.centeredText(font,getTitle(),cx,cy-85,Prefs.accent());
   for(int j=-64;j<64;j++){
    for(int i=-64;i<64;i++){
     int pixel=wheel[(j+64)*128+i+64];
     if(pixel!=0)g.fill(cx-63+i,cy+j,cx-62+i,cy+j+1,pixel);
    }
    g.fill(cx+11,cy+j,cx+25,cy+j+1,java.awt.Color.HSBtoRGB(hue,sat,.5f-j/128f));
   }
   int u=cx-63+Math.round(64*sat*(float)Math.cos(hue*2*Math.PI)),v=cy+Math.round(64*sat*(float)Math.sin(hue*2*Math.PI));
   g.fill(u-3,v-3,u+4,v+4,0xff12141a);g.fill(u-2,v-2,u+3,v+3,0xffffffff);g.fill(u-1,v-1,u+2,v+2,target.rgb);
   int b=cy+64-Math.round(128*brightness);
   g.fill(cx+8,b-1,cx+28,b+2,0xff101219);g.fill(cx+8,b,cx+28,b+1,0xffffffff);
   g.fill(cx+40,cy-58,cx+122,cy-36,target.rgb);
  }
  public void removed(){Prefs.save();super.removed();}
  public void onClose(){minecraft.gui.setScreen(parent);}
  public boolean isPauseScreen(){return false;}
 }
}
