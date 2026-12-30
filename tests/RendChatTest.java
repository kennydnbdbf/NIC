package snowrain.ui;
import java.nio.file.*;
import java.util.*;
public class RendChatTest {
 public static void main(String[] args)throws Exception{
  var q=new RendChat();
  var got=new ArrayList<String>();var expected=new ArrayList<String>();
  int previous=0,inversions=0;long now=0;
  for(String row:args.length==0?List.of("1 2500 0","1 2300 1"):Files.readAllLines(Path.of(args[0]))){
   var f=row.split(" ");int run=Integer.parseInt(f[0]),at=run*100000+Integer.parseInt(f[1]);
   boolean pull=f[2].equals("1");
   if(at<previous)inversions++;
   previous=at;now=Math.max(now,at+(pull?230:0));
   String msg=String.format("%08d %s",at,pull);
   expected.add(msg);q.add(at,pull,msg);q.drain(now,Double.POSITIVE_INFINITY,got::add);
  }
  q.drain(Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY,got::add);
  Collections.sort(expected);assert expected.equals(got);
  System.out.println(got.size()+" messages, "+inversions+" reversals corrected");
  got.clear();q.add(2200,false,"later");q.drain(2500,2039,got::add);assert got.isEmpty();
  q.add(2040,true,"first");q.add(2200,true,"last");q.drain(2600,Double.POSITIVE_INFINITY,got::add);
  assert got.equals(List.of("first","later","last"));
  q.add(3000,true,"stale");q.clear();q.drain(5000,5000,got::add);assert got.size()==3;
  System.out.println("Pending pair, tie and reset PASS");
 }
}
