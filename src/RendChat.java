package snowrain.ui;

import java.util.*;
import java.util.function.Consumer;

// Both damage attribution and late equipment packets can report earlier events.
final class RendChat {
 private record Entry(double at,boolean pull,long order,String message){}
 private final PriorityQueue<Entry> queue=new PriorityQueue<>(Comparator
   .comparingDouble(Entry::at).thenComparing(Entry::pull).thenComparingLong(Entry::order));
 private long sequence;
 void add(double at,boolean pull,String message){
  queue.add(new Entry(at,pull,sequence++,message));
 }
 void drain(double now,double limit,Consumer<String> send){
  // Let the tracker finish the full evidence window plus one client tick.
  double through=Math.min(limit,now-RendTracker.EXTENDED-50);
  while(!queue.isEmpty()&&queue.peek().at<=through)send.accept(queue.remove().message);
 }
 void clear(){queue.clear();sequence=0;}
}
