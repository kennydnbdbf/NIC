package nic.kuudra;

import java.nio.file.*;
import java.util.*;
import java.io.*;

public final class WaypointBook {
 public record Point(int id,String name,int x,int y,int z,int color,boolean fill,boolean outline,boolean phase){
  public Point {
   name=name.strip();
   if(id<1||id==Integer.MAX_VALUE||name.isEmpty()||name.length()>32||name.codePoints().anyMatch(c->Character.isISOControl(c)||c==167)
    ||Math.abs((long)x)>30000000||Math.abs((long)z)>30000000||y< -2048||y>2048||color<0||color>0xffffff)throw new IllegalArgumentException("Invalid waypoint");
  }
  public String xyz(){return x+" "+y+" "+z;}
 }
 private final Path file;
 final TreeMap<Integer,Point> points=new TreeMap<>();
 int next=1;
 boolean enabled=true;
 String error;
 public WaypointBook(Path file){
  this.file=file;
  if(!Files.exists(file))return;
  try(var in=Files.newInputStream(file)){
   Properties p=new Properties();p.load(in);
   enabled=Boolean.parseBoolean(p.getProperty("enabled","true"));
   next=Math.max(1,Integer.parseInt(p.getProperty("next","1")));
   for(String k:p.stringPropertyNames()){
    if(!k.startsWith("point."))continue;
    int id=Integer.parseInt(k.substring(6));
    String[] v=p.getProperty(k).split(" ",6);
    int flags=Integer.parseInt(v[4]);
    Point a=new Point(id,v[5],Integer.parseInt(v[0]),Integer.parseInt(v[1]),Integer.parseInt(v[2]),Integer.parseInt(v[3]),(flags&1)!=0,(flags&2)!=0,(flags&4)!=0);
    points.put(id,a);next=Math.max(next,id+1);
   }
  }catch(Exception e){error="Cannot read "+file+". Original preserved.";System.err.println(error+" "+e);}
 }
 void change(Point add,int remove,boolean show)throws IOException{
  if(error!=null)throw new IOException(error);
  var copy=new TreeMap<>(points);
  if(remove>0&&copy.remove(remove)==null)throw new IOException("Unknown waypoint ID");
  int serial=next;
  if(add!=null){copy.put(add.id(),add);serial=Math.max(next,add.id()+1);}
  Properties p=new Properties();
  p.setProperty("enabled",Boolean.toString(show));p.setProperty("next",""+serial);
  for(Point a:copy.values()){
   int flags=(a.fill()?1:0)|(a.outline()?2:0)|(a.phase()?4:0);
   p.setProperty("point."+a.id(),a.xyz()+" "+a.color()+" "+flags+" "+a.name());
  }
  Files.createDirectories(file.getParent());
  Path tmp=Files.createTempFile(file.getParent(),"nkw-",".tmp");
  try{
   try(var out=Files.newOutputStream(tmp)){p.store(out,"NIC Kuudra waypoints");}
   try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
   catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
  }finally{Files.deleteIfExists(tmp);}
  points.clear();points.putAll(copy);next=serial;enabled=show;
 }
}
