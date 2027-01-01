package snowrain.ui;

import java.util.*;

// Phase-one anchor IDs correspond to the saved Shop, X Cannon and Square survey.
final class TentacleMap {
 record Point(double x,double y,double z){
  double distance(double px,double pz){return (x-px)*(x-px)+(z-pz)*(z-pz);}
 }
 static final Point[] anchors={
  new Point(-68.5,69,-151.5),new Point(-87.5,69,-134.5),new Point(-80,76,-130),
  new Point(-61.5,69,-127.5),new Point(-90,76,-140),
  new Point(-141.5,69,-118.5),new Point(-146.5,69,-125.5),new Point(-144.5,69,-140.5),
  new Point(-147,65,-73),new Point(-129,65,-74),new Point(-157,65,-95),new Point(-125,59,-78)
 };
 static final int SHOP=31,XC=224,SQUARE=3840;
 private static final Point east=new Point(-70.5,79,-134.5),west=new Point(-85.3,78,-128.3);
 private static final Map<Integer,List<Point>> routes=Map.of(
  17,List.of(east),
  16,List.of(east,new Point(-71.5,78,-135.5),new Point(-85.5,78,-128.5)),
  25,List.of(west),
  24,List.of(new Point(-71.7,78,-135.8),new Point(-77.5,78,-135.5),new Point(-71.5,77,-136.5),west),
  64,List.of(new Point(-130.5,78,-114.5),new Point(-134.5,78,-128.5)));
 private final Set<Integer> seen=new HashSet<>(),pending=new HashSet<>();
 int mask,uncertain;
 private long shopChange,xcChange,squareChange;
 boolean baseline;
 void clear(){seen.clear();pending.clear();mask=uncertain=0;shopChange=xcChange=squareChange=0;baseline=false;}
 static int pickupZone(double x,double z){
  if(x>=-150&&x< -124&&z>=-133&&z< -103)return XC;
  if(x>=-96&&x< -54&&z>=-153&&z< -126)return SHOP;
  if(x>=-150&&x< -124&&z>=-94&&z< -78)return SQUARE;
  return 0;
 }
 static int zone(double x,double z){
  if(x>=-160&&x<=-122&&z>=-100&&z<=-70)return SQUARE;
  if(x>=-95&&x<=-55&&z>=-156&&z<=-110)return SHOP;
  if(x>=-152&&x<=-130&&z>=-146&&z<=-112)return XC;
  return 0;
 }
 static int match(double x,double z){
  int zone=zone(x,z),bit=0;
  double best=zone==SQUARE?9:64,second=Double.POSITIVE_INFINITY;
  for(int i=0;i<anchors.length;i++)if((zone&(1<<i))!=0){
   double d=anchors[i].distance(x,z);
   if(d<best){second=best;best=d;bit=1<<i;}
   else second=Math.min(second,d);
  }
  return second-best<1?0:bit;
 }
 boolean observe(long ms,int id,double x,double y,double z,int size){
  boolean first=seen.add(id);
  if(!first&&!pending.contains(id))return false;
  int zone=zone(x,z);
  if(zone==0||ms<9000||size==30){pending.remove(id);return first;}
  // Entity creation can precede the size metadata by several client ticks.
  if(size!=13&&size!=16&&size!=20||y>77||y<55){
   pending.add(id);return first;
  }
  pending.remove(id);
  // Southern spawn lies over 16 blocks from every surveyed Shop block.
  if((size==16||size==20)&&Math.abs(y-59)<.5&&Math.hypot(x+67,z+112)<1)return true;
  int bit=match(x,z);
  if(bit==0||ms>15000&&(mask&bit)==0)uncertain|=zone;
  else if((mask&bit)==0){
   mask|=bit;
   if(zone==SHOP)shopChange=ms;else if(zone==XC)xcChange=ms;else squareChange=ms;
  }
  return true;
 }
 boolean ready(int zone,long ms){
  return baseline&&(uncertain&zone)==0&&ms>=9500&&ms-(zone==SHOP?shopChange:zone==XC?xcChange:squareChange)>=400;
 }
 List<Point> choices(int zone,long ms){
  if(!ready(zone,ms))return List.of();
  return routes.getOrDefault(mask&zone,List.of());
 }
}
