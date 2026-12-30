package snowrain.ui;
import java.util.UUID;

public class RendTrackerTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  var swings=new RendSwings();
  var a=UUID.randomUUID();
  var b=UUID.randomUUID();
  check(!swings.first(a,"TERMINATOR",100,0));
  check(!swings.first(a,"TERMINATOR",100,200));
  check(!swings.first(a,"HOLLOW_WAND",300,200));
  check(swings.first(a,"STARRED_BONE_BOOMERANG",2220,200));
  check(!swings.first(a,"TERMINATOR",2221,200));
  check(swings.first(b,"STARRED_TERMINATOR",2300,200));
  check(RendSwings.message("snowrain",2020,"Ancient Warden Helmet")
    .equals("snowrain swung at 2.02s wearing Ancient Warden Helmet"));
  swings.reset();
  check(swings.first(a,"BONE_BOOMERANG",3200,3100));
  var tr=new RendTracker();
  tr.health(24000,0,400,-1,true);
  tr.health(1024,10,400,-1,true);
  check(tr.next(500)==null);
  tr.reappeared();
  tr.health(23000,600,400,-1,true);
  tr.swing("A","ICE_SPRAY_WAND",false,false,700);
  tr.sound(700);
  tr.health(19000,720,400,-1,true);
  tr.hold("A","STARRED_TERMINATOR",770);
  check(tr.next(869)==null);
  var hit=tr.next(870);
  check(hit!=null&&hit.name().equals("A")&&hit.drop()==4000&&tr.next(900)==null);
  check(tr.next(950)==null);
  var t=new RendTracker();
  t.health(24000,0,300,-1,true);
  t.swing("A","AXE_OF_THE_SHREDDED",false,false,100);
  check(t.hold("A","STARRED_BONE_BOOMERANG",160)==100);
  check(Double.isNaN(t.hold("A","STARRED_BONE_BOOMERANG",161)));
  t.noise(true,100,0,0,0);
  t.noise(false,110,0,0,0);
  t.swing("B","BONE_BOOMERANG",true,true,105);
  check(Double.isNaN(t.swing("B","BONE_BOOMERANG",true,true,105.5)));
  t.noise(true,235,0,0,0);
  t.noise(false,237,0,0,0);
  t.health(18000,240,300,-1,true);
  t.swing("After","TERMINATOR",true,false,241);
  t.health(16000,290,300,-1,true);
  var pair=t.next(500);
  check(pair.name().contains("A")&&pair.name().contains("B")&&!pair.name().contains("After"));
  check(pair.confidence()==RendTracker.Confidence.LIKELY&&pair.drop()==6000);
  check(t.next(500).name().equals("After")&&t.next(500)==null);
  for(float invalid:new float[]{Float.NaN,Float.POSITIVE_INFINITY,-1,1024,50000}){
   t.health(invalid,600,300,-1,true);
   t.health(12000,700,300,-1,true);
   check(t.next(900)==null);
  }
  t.health(10000,920,300,-1,false);
  t.health(8000,960,300,-1,true);
  t.swing("Late","STARRED_TERMINATOR",true,false,961);
  check(t.next(1200).confidence()==RendTracker.Confidence.UNKNOWN&&t.next(1200)==null);
  t.reappeared();
  t.health(23000,0,300,140,true);
  for(int n=0;n<8;n++)t.swing("Spam","TERMINATOR",true,true,100+n*50);
  t.sound(460);
  t.health(20000,480,300,140,true);
  check(t.next(700).confidence()==RendTracker.Confidence.UNKNOWN);
  t.reappeared();
  t.health(23000,0,300,140,true);
  t.swing("X","TERMINATOR",false,false,100);
  t.swing("Y","TERMINATOR",false,false,101);
  t.sound(100);
  t.sound(100.1);
  t.health(20000,150,300,140,true);
  check(t.next(400).confidence()==RendTracker.Confidence.UNKNOWN);
  t.reappeared();
  t.health(23000,0,300,-1,true);
  t.swing("NoWeapon","HOLLOW_WAND",false,false,30);
  check(Double.isNaN(t.hold("NoWeapon","TERMINATOR",181)));
  t.health(20000,220,300,-1,true);
  check(t.next(Double.POSITIVE_INFINITY).confidence()==RendTracker.Confidence.UNKNOWN);
  // Randomized delivery jitter and duplicate input packets. A player whose
  // only swing is after the drop must never get credit for that drop.
  var random=new java.util.Random(6241);
  for(int trial=0;trial<2000;trial++){
   var engine=new RendTracker();
   engine.health(24000,0,400,-1,true);
   double when=500+random.nextDouble()*250;
   engine.swing("Early","BONE_BOOMERANG",true,true,when-150);
   engine.swing("Early","BONE_BOOMERANG",true,true,when-149);
   engine.noise(true,when-10,1,1,1);
   engine.noise(false,when-10+random.nextDouble()*40,1,1,1);
   engine.health(21000,when,400,random.nextInt(601),true);
   engine.health(21000,when+.1,400,100,true);
   engine.swing("Future","STARRED_TERMINATOR",true,false,when+1+random.nextDouble()*100);
   engine.health(19000,when+5+random.nextDouble()*125,400,-1,true);
   check(engine.next(when+149)==null);
   var one=engine.next(when+300);
   var two=engine.next(when+300);
   check(one!=null&&two!=null&&!one.name().contains("Future"));
   check(one.drop()==3000&&two.drop()==2000&&two.at()>one.at());
   check(engine.next(Double.POSITIVE_INFINITY)==null);
  }
  System.out.println("2000 timing and duplicate delivery trials PASS");
  System.out.println("Overlap, deduplication, spectator, bad HP, timing boundaries, burst and ambiguity PASS");
  System.out.println("Swing format, deduplication, reset, delayed weapon and pull timing PASS");
 }
}
