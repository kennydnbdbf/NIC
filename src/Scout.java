package snowrain.ui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class Scout {
 static int horizontal=7,vertical=10,key;
 private static LocalPlayer owner;
 private static Vec3 position;
 private static boolean pressed;
 public static float yaw,pitch;

 static void load(Properties p){
  key=Prefs.binding(p,"camera.key");
  horizontal=Alerts.number(p,"camera.horizontal",7,0,20);
  vertical=Alerts.number(p,"camera.vertical",10,0,20);
 }
 static void save(Properties p){
  p.setProperty("camera.key",""+key);
  p.setProperty("camera.horizontal",""+horizontal);
  p.setProperty("camera.vertical",""+vertical);
 }
 static void settings(Menu m){
  m.group(7,"Freecam","Freecam","Detach the view. Move with movement keys, jump and sneak.",active(),Scout::toggle,()->{
   m.bind(10,"Toggle freecam","Press to detach or return to your player.",key);
   m.add(7,"Horizontal speed","Blocks per frame while moving sideways or forward.",String.format(java.util.Locale.ROOT,"%.2f",horizontal*.05),()->{});
   m.add(7,"Vertical speed","Blocks per frame while rising or descending.",String.format(java.util.Locale.ROOT,"%.3f",vertical*.025),()->{});
  });
 }
 public static boolean active(){
  if(owner==null)return false;
  Minecraft m=Minecraft.getInstance();
  if(owner!=m.player||!owner.isAlive()||m.level!=owner.level()||m.getCameraEntity()!=owner){owner=null;return false;}
  return true;
 }
 static void toggle(){
  Minecraft m=Minecraft.getInstance();
  if(active()||m.player==null||m.getCameraEntity()!=m.player){owner=null;return;}
  owner=m.player;
  var camera=m.gameRenderer.mainCamera();
  position=camera.position();
  yaw=camera.yRot();pitch=camera.xRot();
 }
 public static double turn(double delta,boolean horizontalAxis){
  if(!active())return delta;
  if(horizontalAxis)yaw+=delta*.15;
  else pitch=Math.clamp(pitch+(float)delta*.15f,-90f,90f);
  return 0;
 }
 static void tick(Minecraft m){
  boolean playing=m.player!=null&&m.gui.screen()==null&&m.gui.overlay()==null&&m.isWindowActive()&&!m.isPaused();
  boolean down=key!=0&&InputConstants.isKeyDown(key);
  if(playing&&down&&!pressed)toggle();
  pressed=down;
 }
 public static Vec3 eye(){
  Minecraft m=Minecraft.getInstance();
  if(m.gui.screen()!=null||m.gui.overlay()!=null||!m.isWindowActive()||m.isPaused())return position;
  var o=m.options;
  int f=(o.keyUp.isDown()?1:0)-(o.keyDown.isDown()?1:0);
  int s=(o.keyLeft.isDown()?1:0)-(o.keyRight.isDown()?1:0);
  int u=(o.keyJump.isDown()?1:0)-(o.keyShift.isDown()?1:0);
  double a=Math.toRadians(yaw),speed=horizontal*.05/Math.max(1,Math.hypot(s,f));
  return position=position.add((s*Math.cos(a)-f*Math.sin(a))*speed,u*vertical*.025,(f*Math.cos(a)+s*Math.sin(a))*speed);
 }
}
