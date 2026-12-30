package snowrain.ui;
import java.nio.file.*;
import java.util.*;
public class RendReplay{
 static int run,window;
 static RendTracker tr;
 static void show(RendTracker.Pull p,double dt){
  System.out.printf(Locale.ROOT,"%d\t%.2f\t%s\t%s\t%s%n",run,p.drop()*.0096,p.confidence(),p.name(),p.reason());
 }
 static void flush(double t){if(tr!=null){RendTracker.Pull p;while((p=tr.next(t))!=null)show(p,0);}}
 public static void main(String[] args)throws Exception{
  boolean exact=false;
  for(String line:Files.readAllLines(Path.of(args[0]))){
   String[] f=line.split("\t",-1);
   int n=Integer.parseInt(f[0]);double t=Double.parseDouble(f[1]);
   if(n!=run){flush(Double.POSITIVE_INFINITY);tr=new RendTracker();run=n;exact=false;}
   if(!exact)flush(t-0.01);
   switch(f[2]){
    case "exact"->exact=true;
    case "flush"->flush(t);
    case "start"->window=Integer.parseInt(f[3]);
    case "reset"->tr.reappeared();
    case "hold","equip"->tr.hold(f[3],f[4],t);
    case "swing"->tr.swing(f[3],f[4],Boolean.parseBoolean(f[5]),Boolean.parseBoolean(f[6]),t);
    case "sound","hurt"->tr.noise(f[2].equals("sound"),t,Double.parseDouble(f[3]),Double.parseDouble(f[4]),Double.parseDouble(f[5]));
    case "health"->{float hp=Float.parseFloat(f[3]);boolean visible=Boolean.parseBoolean(f[4]);tr.health(hp,t,exact?Integer.parseInt(f[5]):window,exact?Integer.parseInt(f[6]):-1,visible);}
   }
  }
  flush(Double.POSITIVE_INFINITY);
 }
}
