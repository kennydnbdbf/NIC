package snowrain.ui;

import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

final class DoublePearl {
 private static final Pattern BAR=Pattern.compile("^\\[[| ]+]\\s*(\\d{1,3})%$");
 static boolean enabled;
 private static int level,carrier=-1;
 private static long until;
 static void reset(){level=0;carrier=-1;until=0;}
 static void progress(String line,long now){
  var hit=BAR.matcher(line);
  if(!hit.matches())return;
  int n=Integer.parseInt(hit.group(1));
  if(n==0||n>=100)reset();
  else until=now+1200;
 }
 static void message(String line,String name){
  if(line.equals("You retrieved some of Elle's supplies from the Lava!")||
     line.equals("You moved and the Chest slipped out of your hands!")||
     line.equals(name+" dropped Elle's supplies back into the lava! Oops!"))reset();
 }
 static boolean collecting(long now){return now<until;}
 static boolean skull(ItemStack s){
  return s.is(Items.PLAYER_HEAD)||s.is(Items.SKELETON_SKULL)||s.is(Items.WITHER_SKELETON_SKULL)
   ||s.is(Items.ZOMBIE_HEAD)||s.is(Items.CREEPER_HEAD)||s.is(Items.PIGLIN_HEAD)||s.is(Items.DRAGON_HEAD);
 }
 static int severity(AABB box,Vec3 eye,AABB body){
  return box.contains(eye)?2:box.intersects(body)?1:0;
 }
 static boolean update(int next,int id){
  boolean sound=next==2&&(level!=2||carrier!=id);
  level=next;carrier=id;return sound;
 }
 static void tick(Minecraft m,long now){
  if(!enabled||!collecting(now)){reset();return;}
  var player=m.player;
  var body=player.getBoundingBox();
  var eye=player.getEyePosition();
  int best=0,id=-1;
  double distance=Double.POSITIVE_INFINITY;
  for(var giant:m.level.getEntitiesOfClass(Giant.class,body.inflate(.1))){
   if(!giant.isAlive()||giant.getY()>=67||!skull(giant.getMainHandItem()))continue;
   int rank=severity(giant.getBoundingBox(),eye,body);
   double d=player.distanceToSqr(giant);
   if(rank>best||rank==best&&d<distance){best=rank;distance=d;id=giant.getId();}
  }
  if(update(best,id))player.playSound(SoundEvents.VILLAGER_NO,1f,1.15f);
 }
 static void draw(Minecraft m,GuiGraphicsExtractor g,long now){
  if(!enabled||level==0||!collecting(now))return;
  var pose=g.pose();pose.pushMatrix();
  try{
   pose.translate(g.guiWidth()/2f,g.guiHeight()/2f+10);pose.scale(2f,2f);
   g.centeredText(m.font,level==2?"Need Double Pearl":"Possible Double Pearl",0,0,level==2?0xffff5555:0xffffffff);
  }finally{pose.popMatrix();}
 }
}
