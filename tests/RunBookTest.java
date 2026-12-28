package snowrain.ui;
import java.nio.file.*;
import java.util.*;
import java.io.*;

public class RunBookTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  for(boolean joy:new boolean[]{false,true}){
   var timer=new KuudraTiming();int duration=joy?24:22;
   timer.startBone(joy);
   for(int i=1;i<=duration;i++){
    timer.startBone(!joy);
    check(timer.boneTick()==(i==duration));
    check(timer.bone==duration-i);
   }
   check(timer.rend==20);
   for(int i=1;i<=20;i++){check(!timer.boneTick());check(timer.rend==20-i);}
   check(timer.cooldown==0);
   timer.startBone(joy);
   for(int i=0;i<32;i++)timer.boneTick();
   timer.startBone(!joy);check(timer.rend==0&&timer.bone==(joy?22:24));
  }
  System.out.println("Backbone normal, Joy, cooldown and Rend expiry PASS");
  var dir=Files.createTempDirectory("nic-statistics");
  var b=new RunBook(dir);
  String start="[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!";
  b.message("A entered Kuudra's Hollow, Infernal Tier!","Me",1);
  b.message(start,"Me",1000);b.message(start,"Me",1030);
  b.message("Party > A: KUUDRA DOWN!","Me",1050);
  b.message("[MVP+] Alex recovered one of Elle's supplies! (1/6)","Me",1200);
  b.message("☠ You died and became a ghost.","Me",1500);
  b.message("[NPC] Elle: OMG! Great work collecting my supplies!","Me",2000);
  b.message("[NPC] Elle: Phew! The Ballista is finally ready! It should be strong enough to tank Kuudra's blows now!","Me",5000);
  b.message("Elle has been eaten by Kuudra!","Me",5100);check(b.phase==3);
  b.message("Alex has been eaten by Kuudra!","Me",5500);
  b.message("Alex destroyed one of Kuudra's pods!","Me",6200);
  b.message("Alex has been eaten by Kuudra!","Me",6300);check(b.phase==5);
  b.message("[NPC] Elle: POW! SURELY THAT'S IT! I don't think he has any more in him!","Me",7000);
  b.advance(7,7800);b.message("KUUDRA DOWN!","Me",9000);b.message("KUUDRA DOWN!","Me",9001);
  check(b.runs.size()==1&&Arrays.equals(b.best[5],new long[]{1000,3000,500,700,800,800,1200,8000}));
  b.message(start,"Me",10000);b.message(start,"Me",16000);b.message("DEFEAT","Me",20000);
  b.claim(new RunBook.Claim(1,true,Map.of("Shard",2),Map.of("Shard",210L),20,10,true));
  b=new RunBook(dir);
  check(b.runs.size()==3&&b.best[5][7]==8000&&b.runs.get(0).deaths().get("Me")==1);
  check(b.runs.get(0).supplies().get("Alex")==1&&b.claims.getFirst().net()==390&&!b.error);
  b.message("A entered Kuudra's Hollow, Infernal Tier!","Me",21000);
  b.message("KUUDRA DOWN!","Me",23000);
  b.message("KUUDRA DOWN!","Me",23001);
  check(b.runs.size()==4&&b.runs.getLast().total()==0&&b.best[5][7]==8000);
  check(!new RunBook.Claim(2,false,Map.of(),Map.of(),0,0,true).complete());
  check(!new RunBook.Claim(3,false,Map.of("Unknown",1),Map.of(),0,0,true).complete());
  System.out.println("Splits, deaths, supply, restart, defeat, claims and reload PASS");
  if(args.length>0){
   b=new RunBook(null);long n=0;
   var in=new BufferedReader(new InputStreamReader(System.in,java.nio.charset.StandardCharsets.UTF_8));
   for(String line;(line=in.readLine())!=null;)b.message(line,"Me",n+=500);
   System.out.println("Historical replay: "+b.runs.size()+" results, "+b.runs.stream().filter(RunBook.Run::won).count()+" wins, "+b.runs.stream().filter(r->r.won()&&r.splits()[6]>0).count()+" completed P4, "+b.runs.stream().filter(r->r.tier()>0).count()+" tiered");
  }
 }
}
