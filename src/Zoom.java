package snowrain.ui;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
public final class Zoom {
 public static int key=InputConstants.KEY_C,base=4;
 public static boolean smooth=true,scroll=true,slow=true;
 static double factor=1,goal=1;
 static long last;
 static boolean held;
 static boolean down(){
  var m=Minecraft.getInstance();
  return m.player!=null&&m.level!=null&&m.gui.screen()==null&&m.gui.overlay()==null&&m.isWindowActive()&&Prefs.valid(key)&&!m.options.keyDebugModifier.isDown()&&InputConstants.isKeyDown(key);
 }
 public static boolean wheel(double amount){
  if(!scroll||amount==0||!Double.isFinite(amount)||!down())return false;
  goal=Math.clamp((held?goal:base)*Math.pow(1.25,amount),1.25,32);held=true;
  return true;
 }
 public static float angle(float fov,double power){
  if(power<=1||fov<=0||fov>=179)return fov;
  return (float)Math.toDegrees(2*Math.atan(Math.tan(Math.toRadians(fov)*.5)/power));
 }
 public static float apply(float fov){
  long now=System.nanoTime();
  boolean pressed=down();
  if(!pressed)goal=1;
  else if(!held)goal=base;
  held=pressed;
  double dt=last==0?.016:Math.clamp((now-last)*1e-9,0d,.1d);
  last=now;
  if(!smooth||Minecraft.getInstance().player==null)factor=goal;
  else if(factor!=goal){
   factor=Math.exp(Math.log(factor)+(Math.log(goal)-Math.log(factor))*(1-Math.exp(-dt*20)));
   if(Math.abs(factor-goal)<.001)factor=goal;
  }
  return angle(fov,factor);
 }
 public static double scale(double amount){return slow?amount/factor:amount;}
}
