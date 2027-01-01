package snowrain.ui;
import snowrain.ui.Wearables.Builder;
import static snowrain.ui.CollectionsArt.*;

final class BundleArt {
 private static final int INK=0x241d37,VIOLET=0x563a87,SOUL=0x47f5cc,ICE=0xd4fff3,
  BRASS=0xefa644,COPPER=0xac532a,IRON=0x313947,GLASS=0x63deff,
  MILK=0xfff4dd,JAM=0xe52e54,ROSE=0xff93ad,LEAF=0x57bc68;
 static void build(Builder b,int id){
  switch(id){
   case 45 -> hat(b);
   case 46 -> wisp(b);
   case 47 -> lantern(b);
   case 48 -> cake(b);
   case 49 -> mochi(b);
   case 50 -> cape(b);
   case 51 -> goggles(b);
   case 52 -> bird(b);
   case 53 -> wings(b);
  }
 }
 static void hat(Builder b){
  b.b(0,-.45,0,13,.83,11,INK);
  b.b(0,-.45,0,11,.85,13,INK);
  b.b(0,-1.55,0,8.6,1.5,8.6,VIOLET);
  b.b(0,-2.16,0,8.7,.32,8.7,BRASS);
  for(int i=0;i<5;i++){
   double w=7-i*1.27;
   b.b(.21*i*i,-3-i*1.21,0,w,1.5,w,i%2==0?0x34264f:INK);
  }
  b.b(4.5,-7.41,0,1.2,1.04,1.35,VIOLET);
  b.b(4.87,-6.18,0,.16,1.62,.16,BRASS);
  star(b,4.87,-5.22,0,2,BRASS);
  star(b,0,-1.79,-4.47,3.2,SOUL);
  star(b,-1.8,-3.18,-3.62,1.21,MILK);
 }
 static void wisp(Builder b){
  b.b(0,0,0,4.6,4.1,3.96,ICE);
  b.b(0,-2.24,0,3.45,.65,3.1,ICE);
  face(b,-2.04,INK);
  for(int i=-2;i<=2;i++)b.b(i*.91,2.21,0,.92,i%2==0?1.84:.87,3.94,SOUL);
  for(int s:new int[]{-1,1})b.b(s*2.35,.67,-1.36,1.07,1.47,1.62,MILK);
  b.b(0,1.47,0,4.72,.58,4.09,VIOLET);
  star(b,0,1.51,-2.19,1.61,BRASS);
  for(int i=0;i<3;i++)b.b(.32*i,-2.8-i*.5,0,1.25-i*.36,.64,1.25-i*.36,SOUL);
 }
 static void lantern(Builder b){
  for(int s:new int[]{-1,1}){
   b.b(s*1.81,-4.8,0,.61,2.91,.7,BRASS);
   for(int z:new int[]{-1,1})b.b(s*2.83,1,z*1.55,.61,7,.64,INK);
  }
  b.b(0,-6.14,0,4.16,.63,.74,BRASS);
  for(int i=0;i<3;i++)b.b(0,-2.38-i*.64,0,7.7-i*1.72,.68,4.82-i*.81,i==1?VIOLET:INK);
  b.b(0,1,0,5.5,6.42,3.13,SOUL);
  for(int s:new int[]{-1,1}){
   b.b(0,1+s*3.23,0,6.71,.51,4.21,BRASS);
   star(b,0,1,s*1.74,4.87,ICE);
  }
  b.b(0,4.86,0,7.42,.84,4.47,INK);
  b.b(0,5.7,0,2.5,1,2.5,VIOLET);
  star(b,0,7.14,0,2.44,BRASS);
 }
 static void berry(Builder b,double x,double y,double z){
  b.b(x,y,z,1.69,1.34,1.64,JAM);
  b.b(x,y+.83,z,1,.57,1,ROSE);
  b.b(x,y-.8,z,1.77,.35,.76,LEAF);
  b.b(x,y-.83,z,.66,.42,1.8,LEAF);
  for(int s:new int[]{-1,1})b.b(x+s*.4,y,z-.84,.18,.27,.11,MILK);
 }
 static void cake(Builder b){
  b.b(0,-.29,0,9.82,.54,9.82,ROSE);
  for(int i=0;i<3;i++)b.b(0,-.95-i*.71,0,8.35,.73,8.35,i==1?JAM:0xffc88e);
  b.b(0,-3,0,8.7,.74,8.7,MILK);
  for(int s:new int[]{-1,1}){
   for(int i=-3;i<=3;i+=2){
    b.b(i,-2.64,s*4.22,1.12,i==s?1.83:1.04,.34,MILK);
    b.b(s*4.22,-2.64,i,.34,i==s?1.83:1.04,1.12,MILK);
   }
   berry(b,s*2.65,-4.18,-2.53);
   berry(b,s*2.65,-4.18,2.53);
  }
  b.b(0,-4,0,2.98,1.41,2.98,MILK);
  berry(b,0,-5.52,0);
 }
 static void mochi(Builder b){
  b.b(0,0,0,4.9,3.75,4,0xffc38d);
  b.b(0,.5,-1.73,4.63,2.38,.73,MILK);
  b.b(0,2,0,3.96,1.84,3.1,MILK);
  face(b,-2.16,INK);
  for(int s:new int[]{-1,1}){
   b.b(s*1.72,-1.94,0,1.44,1.51,1.38,0xffc38d);
   b.b(s*1.72,-2,-.71,.91,.91,.23,ROSE);
   b.b(s*1.2,2.85,-.83,1.07,.59,1.43,ROSE);
   b.b(s*1.04,1.83,-2,.81,.94,.87,0xffc38d);
  }
  berry(b,0,1.79,-2.24);
 }
 static void cape(Builder b){
  b.b(0,8,0,10,16,.55,0x972542);
  for(int i=0;i<5;i++)for(int j=0;j<8;j++)
   b.b(2*i-4,2*j+1,-.31,2,2,.14,(i%2+j%2)==0?JAM:(i%2+j%2)==1?ROSE:MILK);
  String[] fruit={"...g.g...","..ggggg..",".rrrgrrr.","rrrrrrrrr","ryrrryrrr","rrryrrryr",".rrrrrrr.","..ryrrr..","...rrr...","....r...."};
  for(int y=0;y<fruit.length;y++)for(int x=0;x<fruit[y].length();x++){
   char c=fruit[y].charAt(x);
   if(c!='.')b.b(x-4,y+3,-.48,1,1,.19,c=='g'?0x218451:c=='y'?MILK:0xbd1235);
  }
  for(int i=-4;i<=4;i++)b.b(i,14.9,-.45,1,i%2==0?1.93:1,.24,MILK);
 }

 static void goggles(Builder b){
  band(b,0x603329);
  b.b(0,-.58,-4.98,7,.64,.72,COPPER);
  for(int s:new int[]{-1,1}){
   double x=s*2.39;
   b.b(x,-.57,-5.11,4.14,3,1.36,BRASS);
   b.b(x,-.57,-5.11,3,4.14,1.37,BRASS);
   b.b(x,-.57,-5.84,3.21,3.21,.34,IRON);
   b.b(x,-.57,-6.07,2.59,2.59,.23,0x1674a2);
   b.b(x,-1.03,-6.22,2.59,1.62,.12,GLASS);
   b.b(x-.54,-1.18,-6.33,.68,.68,.14,ICE);
   b.b(s*4.92,-.27,-2.16,.83,2.32,2.36,COPPER);
   b.b(s*5.39,-.27,-2.16,.32,1,1,BRASS);
  }
 }
 static void bird(Builder b){
  b.b(0,0,0,4.44,3.34,3.72,COPPER);
  b.b(0,1.98,0,3.24,2.13,2.91,IRON);
  b.b(0,.71,-2.22,1.04,.68,1.12,BRASS);
  for(int s:new int[]{-1,1}){
   b.b(s*1.1,-.34,-1.96,2,2,.48,BRASS);
   b.b(s*1.1,-.34,-2.28,1.49,1.49,.22,IRON);
   b.b(s*1.1,-.34,-2.46,.78,.85,.21,GLASS);
   b.b(s*1.83,1.67,0,.82,1.98,2.14,BRASS);
   b.b(s*.89,3.11,-.72,.92,.49,1.68,COPPER);
   b.b(s*.61,-3,0,1.28,1.28,.54,BRASS);
   b.b(s*.61,-3,-.31,.55,.55,.14,IRON);
  }
  b.b(0,-2.06,0,.47,1.12,.51,BRASS);
  star(b,0,2.07,-1.59,1.92,GLASS);
 }
 static void wings(Builder b){
  for(int s:new int[]{-1,1}){
   b.part=s;
   for(int i=0;i<6;i++){
    double x=s*(2.45+i*2.26),y=-1-i*1.54,h=10.6-i*.94;
    b.b(x,y+h/2,0,2.21,h,.69,IRON);
    b.b(x,y+h/2,-.41,1.53,h-.62,.29,i%2==0?COPPER:BRASS);
    b.b(x,y+h-1.42,-.61,1.23,.57,.17,GLASS);
    b.b(x,y,-.35,2.41,2.13,1.39,COPPER);
    b.b(x,y,-1.11,1.04,1.04,.25,BRASS);
    b.b(x,y,-1.29,.5,.5,.18,IRON);
    b.b(x+s*.87,y-1.02,0,1.45,1.63,.88,BRASS);
   }
   b.part=0;
  }
  for(int i=0;i<8;i++){
   double a=i*Math.PI/4;
   b.b(3*Math.cos(a),1+3*Math.sin(a),-1.52,1.37,1.37,.79,BRASS);
  }
  b.b(0,1,-1.68,5.25,5.25,.78,COPPER);
  b.b(0,1,-2.19,4.12,4.12,.32,MILK);
  b.b(0,.29,-2.45,.38,1.82,.23,IRON);
  b.b(.61,1,-2.45,1.52,.38,.23,IRON);
  b.b(0,1,-2.61,.71,.71,.25,GLASS);
 }
}
