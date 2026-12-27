package snowrain.ui;
public final class HealTest {
 static void check(boolean value){if(!value)throw new AssertionError("Heal");}
 public static void run(){
  for(String name:new String[]{"Totem of Healing","Med Kit","Cool Off","Heal Wounds","Recovery","Spring Healing"})
   check(Heal.known(name));
  for(String name:new String[]{"Totem of Damage","Healing Potion","", "Recovery II","Heal","Shatter"})
   check(!Heal.known(name));
  var gate=new Heal.Gate();
  check(!gate.low(100,200,50,100));
  check(gate.low(99,200,50,100));
  gate.used(100,50000);
  check(!gate.low(99,200,50,50100));
  check(!gate.low(100,200,50,200));
  check(!gate.low(10,200,50,50099));
  check(gate.low(10,200,50,50100));
  check(!gate.low(0,200,50,50101));
  check(!gate.low(Float.NaN,200,50,50101));
  System.out.println("HEAL PASS");
 }
}
