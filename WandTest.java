package snowrain.ui;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.*;
public class WandTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void run(){
  check(Wand.model(Identifier.parse("hypixel_ravengard:item/weapons/staves/dark/dark_staff")));
  check(Wand.model(Identifier.parse("hypixel_ravengard:item/weapons/sceptres/onyx/onyx_sceptre")));
  check(!Wand.model(Identifier.parse("hypixel_ravengard:item/weapons/staves/dark/dark_staff_greyed")));
  check(!Wand.model(Identifier.parse("minecraft:item/weapons/wands/fake")));
  check(Wand.duration("Cooldown: 0.45s")==450);
  check(Wand.duration("1,2s Cooldown")==1200);
  check(Wand.duration("\ue22e 250ms")==250);
  check(Wand.duration("Cooldown: 9 ticks")==450);
  check(Wand.duration("\u00a7aCooldown \ue22e 1.5 Seconds")==1500);
  check(Wand.duration("Cooldown Reduction 5%")==0);
  check(Wand.duration("0.5s effect")==0);
  check(Wand.duration("Cooldown: 0s")==0);
  Vec3 s=new Vec3(0,0,0),e=new Vec3(13,0,0);
  check(Wand.distance(s,e,new AABB(12,-1,-1,14,1,1))==144);
  check(!Double.isFinite(Wand.distance(s,e,new AABB(14,-1,-1,15,1,1))));
  check(!Double.isFinite(Wand.distance(s,new Vec3(3,0,0),new AABB(4,-1,-1,5,1,1))));
  System.out.println("WAND PASS");
 }
 public static void main(String[] args){run();}
}
