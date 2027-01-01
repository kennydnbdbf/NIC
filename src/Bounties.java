package snowrain.ui;

import java.time.*;
import java.util.Random;

final class Bounties {
 static final int LOGIN=50,PRIZE=100;
 enum Goal { WIN,FAST,CLEAN,KILL,ESCAPE,PERFECT,VICTORY }
 record Task(String label,Goal goal,int target){}
 static final class Day {
  final long date;
  final Task[] tasks;
  final int[] progress=new int[3];
  boolean login;
  Day(long date){
   this.date=date;
   var random=new Random(date*0x9E3779B97F4A7C15L);
   tasks=new Task[]{
    switch(random.nextInt(3)){
     case 0 -> new Task("Defeat Kuudra three times",Goal.WIN,3);
     case 1 -> new Task("Defeat Kuudra in under 60 seconds",Goal.FAST,1);
     default -> new Task("Defeat Kuudra without a party death",Goal.CLEAN,1);
    },
    switch(random.nextInt(3)){
     case 0 -> new Task("Get three Ravengard player kills",Goal.KILL,3);
     case 1 -> new Task("Escape Ravengard without dying",Goal.PERFECT,1);
     default -> new Task("Escape Ravengard twice",Goal.ESCAPE,2);
    },
    new Task("Defeat Kuudra or escape Ravengard",Goal.VICTORY,2+random.nextInt(3))
   };
  }
  int advance(Goal... events){
   int total=0;
   for(int i=0;i<tasks.length;i++){
    var task=tasks[i];
    if(progress[i]>=task.target)continue;
    for(Goal event:events)if(event==task.goal){
     if(++progress[i]==task.target)total+=PRIZE;
     break;
    }
   }
   return total;
  }
 }
 static long today(){return LocalDate.now(ZoneOffset.UTC).toEpochDay();}
}
