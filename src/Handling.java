package snowrain.ui;
import java.util.Properties;

final class Handling {
 // Tenths of a 60 Hz frame. Three time units per millisecond.
 static int arr,das,dcd,sdf,irs;
 static boolean protect,cancel,priority;
 static {reset();}
 static void reset(){load(new Properties());}
 static void load(Properties p){
  arr=Alerts.number(p,"flux.arr",20,0,50);
  das=Alerts.number(p,"flux.das",100,0,300);
  dcd=Alerts.number(p,"flux.dcd",0,0,200);
  sdf=Alerts.number(p,"flux.sdf",20,1,41);
  irs=Alerts.number(p,"flux.irs",2,0,2);
  protect=Boolean.parseBoolean(p.getProperty("flux.protect","true"));
  cancel=Boolean.parseBoolean(p.getProperty("flux.cancel","false"));
  priority=Boolean.parseBoolean(p.getProperty("flux.priority","true"));
 }
 static void save(Properties p){
  p.setProperty("flux.arr",""+arr);p.setProperty("flux.das",""+das);
  p.setProperty("flux.dcd",""+dcd);p.setProperty("flux.sdf",""+sdf);
  p.setProperty("flux.irs",""+irs);p.setProperty("flux.protect",""+protect);
  p.setProperty("flux.cancel",""+cancel);p.setProperty("flux.priority",""+priority);
 }
 static String frames(int n){return (n%10==0?""+n/10:""+n/10f)+"F";}
 static String ms(int n){return Math.round(n*5/3f)+" ms";}
 static void rows(Menu m){
  m.group(21,"Snowtris handling","Snowtris handling","Adjust movement and buffering",null,null,()->{
   m.add(21,"ARR","Repeat interval • "+ms(arr)+".  Zero slides to the wall.",frames(arr),()->{});
   m.add(21,"DAS","Repeat delay • "+ms(das)+".  Hold left or right to repeat.",frames(das),()->{});
   m.add(21,"DCD","Cut delay • "+ms(dcd)+".  Pause charged movement on spawn or rotation.",frames(dcd),()->{});
   m.add(21,"SDF","Soft drop speed.  Max drops to the floor without locking.",sdf==41?"Instant":sdf+"x",()->{});
   m.add(21,"Prevent accidental hard drops","100 ms guard after auto-lock.  Manual drops stay fast.",protect,()->protect=!protect);
   m.add(21,"Cancel DAS on direction change","Restart the repeat delay when reversing.",cancel,()->cancel=!cancel);
   m.add(21,"Prefer soft drop over movement","Resolve downward movement first when both are due.",priority,()->priority=!priority);
   m.add(21,"Rotation buffering (IRS)","Buffer turns on spawn.  Hold uses held keys. Tap queues turns for the first frame.",new String[]{"Off","Hold","Tap"}[irs],()->irs=(irs+1)%3);
   m.add(21,"Reset handling","Restore handling defaults only.","Reset",Handling::reset);
   m.add(21,"Test handling","Play a sprint with these settings.","Test",()->net.minecraft.client.Minecraft.getInstance().gui.setScreen(new Flux(m)));
  });
 }
}
