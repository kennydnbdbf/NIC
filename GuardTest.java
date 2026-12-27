package snowrain.ui;
public final class GuardTest {
 private static void check(boolean ok){if(!ok)throw new AssertionError("Guard");}
 public static void run(){
  check(Guard.shieldPath("item/weapons/shields/raven/raven"));
  check(Guard.shieldPath("weapons/shields/buckler/buckler"));
  check(!Guard.shieldPath("item/weapons/shields/buckler/buckler_greyed"));
  check(!Guard.shieldPath("item/consumables/potions/shielding"));
  check(!Guard.shieldPath("entity/queue/shield"));
  check(!Guard.stamina(0)&&!Guard.stamina(Float.NaN)&&Guard.stamina(1));
  check(Guard.keep(999,1000,.1f,3,3));
  check(!Guard.keep(1000,1000,1,3,3));
  check(!Guard.keep(999,1000,0,3,3));
  check(!Guard.keep(999,1000,1,2,3));
  System.out.println("GUARD PASS");
 }
}
