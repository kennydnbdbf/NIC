package snowrain.ui;

// Solve for the launch direction at fixed speed using discrete drag and gravity.
final class PearlArc {
 record Aim(double x,double y,double z,double ticks){}
 static Aim solve(double dx,double dy,double dz,boolean high){
  double radius=Math.hypot(dx,dz);
  if(radius<=.16)return null;
  double horizontal=Math.sqrt(radius*radius-.16*.16);
  double yaw=Math.atan2(dx,dz)+Math.asin(.16/radius);
  double travel=0,drop=0,speed=1.5,gravity=0;
  boolean outside=true;
  for(int tick=0;tick<142;tick++){
   double reach=travel+speed,vertical=dy+drop+gravity;
   boolean next=horizontal*horizontal+vertical*vertical>reach*reach;
   if(next!=outside&&next==high){
    double lo=0,hi=1;
    for(int i=0;i<24;i++){
     double f=(lo+hi)*.5,r=travel+speed*f,v=dy+drop+gravity*f;
     if((horizontal*horizontal+v*v>r*r)==outside)lo=f;else hi=f;
    }
    double length=travel+speed*hi;
    return new Aim(horizontal*Math.sin(yaw)/length,(dy+drop+gravity*hi)/length,horizontal*Math.cos(yaw)/length,tick+hi);
   }
   outside=next;travel=reach;drop+=gravity;
   speed*=.99f;gravity=gravity*.99f+.03f;
  }
  return null;
 }
}
