package snowrain.ui;
import snowrain.ui.Wearables.Builder;

final class CollectionsArt {
 private static final int CREAM=0xfff5da,GOLD=0xffc448,DARK=0x211c38,PINK=0xff899e,TEAL=0x33eacb,BLUE=0x2257aa,LILAC=0xc899ff;
 static void build(Builder b,int id){
  switch(id){
   case 33 -> reef(b);
   case 34 -> jelly(b);
   case 35 -> fins(b);
   case 36 -> wreath(b);
   case 37 -> bunny(b);
   case 38 -> hive(b);
   case 39 -> orbit(b);
   case 40 -> cat(b);
   case 41 -> sky(b);
   case 42 -> horns(b);
   case 43 -> bao(b);
   case 44 -> dragonWings(b);
  }
 }
 static void face(Builder b,double z,int ink){
  for(int s:new int[]{-1,1}){
   b.b(1.13*s,0,z,.55,.73,.16,ink);
   b.b(1.13*s-.1,-.19,z-.1,.22,.23,.09,CREAM);
   b.b(1.56*s,.53,z,.61,.25,.16,PINK);
  }
  b.b(0,.41,z,.43,.21,.15,ink);
 }
 static void band(Builder b,int c){
  for(int s:new int[]{-1,1}){
   b.b(0,-.18,s*4.62,9.7,.78,.62,c);
   b.b(4.62*s,-.18,0,.62,.78,9.7,c);
  }
 }
 static void star(Builder b,double x,double y,double z,double r,int c){
  b.b(x,y,z,r,.23*r,.18,c);b.b(x,y,z,.23*r,r,.19,c);
  b.b(x,y,z-.1,.42*r,.42*r,.15,CREAM);
 }
 static void reef(Builder b){
  band(b,BLUE);
  for(int s:new int[]{-1,1}){
   for(int i=0;i<5;i++){
    b.b(s*(1+i*.82),-.73-i*.17,-4.71,.89,1+i*.21,.78,i%2==0?TEAL:0x24adbd);
    b.b(s*4.76,-.88,3.8-i*1.9,.76,.74,.72,CREAM);
   }
   for(int i=0;i<3;i++){
    double x=s*(4+i*.86),y=-2.5-i*.92;
    b.b(x,y,-1.7,.94,1.67,.82,0xfa647b);
    b.b(x+s*.11,y-.65,-1.72,.92,.49,.87,0xffac89);
    b.b(x-s*.78,y-.12,-1.7,.74,.55,.65,PINK);
    b.b(x-s*1.08,y-.65,-1.7,.52,.86,.54,0xffab8b);
   }
  }
  star(b,0,-1.33,-5.15,2.95,GOLD);
 }
 static void jelly(Builder b){
  b.b(0,-.52,0,4.8,2.54,4.18,0x56dbe9);
  b.b(0,-1.86,0,3.85,.92,3.39,0x8cfff3);
  b.b(0,-2.36,0,2.39,.4,2.05,0xdfffff);
  b.b(0,.95,0,5.23,.54,4.46,0x9d8df6);
  face(b,-2.14,DARK);
  for(int i=-2;i<=2;i++){
   b.b(i,-1.15,-2.11,.34,.32,.11,CREAM);
   b.b(i,1.23,-1.78,.74,.61,.77,0xe4bfff);
   b.part=i==0?0:Integer.signum(i);
   for(int j=0;j<3;j++)b.b(i+.22*Math.sin(i+j),1.69+j*.62+(i%2==0?.23:0),-.76+Math.abs(i%2),.42,.77,.44,j==2?TEAL:LILAC);
   b.part=0;
  }
 }
 static void fins(Builder b){
  for(int s:new int[]{-1,1}){
   b.part=s;
   for(int i=0;i<13;i++){
    double x=s*(2+i),y=-.61*i-.034*i*i,h=9-i*.56;
    b.b(x,y+h*.5,0,1.06,h,.65,i%4==0?0x1bbac8:BLUE);
    b.b(x,y,-.15,1.13,1.04,.89,TEAL);
    b.b(x,y+h,-.15,1.14,.75,.9,0x9996fb);
    b.b(x,y+.84,-.43,.88,.52,.24,0xdcfffb);
    if(i%3==1)b.b(x,y+h*.53,-.42,.48,.48,.18,0xabfbff);
    if(i<8)b.b(x,4+i*.25,-.6,1.11,4.3-i*.39,.81,i%3==0?TEAL:0x168eae);
   }
   b.part=0;
  }
  star(b,0,1,-1.26,4.51,GOLD);
 }
 static void daisy(Builder b,double x,double y,double z,double r){
  for(int i=0;i<6;i++)b.b(x+r*.71*Math.cos(i*Math.PI/3),y+r*.71*Math.sin(i*Math.PI/3),z,r*.68,r*.66,r*.52,CREAM);
  b.b(x,y,z-.22,r*.91,r*.91,.72,GOLD);
 }
 static void wreath(Builder b){
  band(b,0x407448);
  for(int s:new int[]{-1,1}){
   for(int i=0;i<5;i++)b.b(4.65*s,-.62-i%2*.32,i*1.92-3.85,1.28,1.02,1.51,i%2==0?0xabe164:0x75b752);
   for(int i=0;i<3;i++)b.b(s*(2.45+i*.67),-1.42-i*.65,-1,1.31,1.38,1.33,0x70382b);
   b.b(s*4.51,-3.84,-1,1.61,1.62,1.62,GOLD);
   b.b(s*4.51,-4.06,-1.84,.7,.39,.09,CREAM);
   daisy(b,s*3.86,-.55,-4.93,1.25);
   daisy(b,s*1.8,-1.12,-4.95,.85);
  }
  daisy(b,0,-.71,-5,1.33);
 }
 static void bunny(Builder b){
  b.b(0,0,0,4.11,3.19,3.76,CREAM);
  face(b,-1.94,DARK);
  for(int s:new int[]{-1,1}){
   b.b(s*1.17,-2.67,0,1.04,2.73,1.04,CREAM);
   b.b(s*1.17,-2.64,-.55,.52,1.78,.16,PINK);
   b.b(s*.84,3.13,-.75,.97,.67,1.47,CREAM);
   b.part=s;
   b.b(s*1.92,1.85,.64,1.02,1.39,.64,0xa0eaf8);
   b.b(s*2.35,1.41,.63,.78,1.21,.68,0xdfffff);
   b.part=0;
  }
  for(int i=0;i<4;i++)b.b(0,1.58+.39*i,0,2.87-.09*i,.41,2.73,i%2==0?GOLD:0x643a2e);
  daisy(b,1.45,-1.28,-1.93,.7);
 }
 static void hive(Builder b){
  for(int i=0;i<8;i++){
   double w=9.4-Math.pow(i-3.5,2)*.39;
   b.b(0,i*1.24-4.4,-1,w,1.21,4.2,i%2==0?0xffbd3e:0xf59820);
   b.b(0,i*1.24-4.68,-3.16,w-.52,.25,.22,0xffe98a);
  }
  b.b(0,2,-3.31,3,2.7,.52,0x643624);b.b(0,1,-3.31,2,1.73,.55,0x643624);
  for(int s:new int[]{-1,1}){
   b.b(2.94*s,-2.28,-3.41,1.17,2.11,.58,GOLD);
   daisy(b,3.58*s,-2.83,-3.84,1.04);
   b.b(s*3.66,2.46,-3.11,1.56,.86,.55,0x81b44a);
  }
 }
 static void orbit(Builder b){
  for(int i=0;i<40;i++){
   double a=i*Math.PI/20;
   b.b(6*Math.cos(a),-2.6+Math.sin(a),6*Math.sin(a),1.03,.21,1.03,i%5==0?CREAM:LILAC);
  }
  b.b(-4.3,-3,-4.24,2.42,2.36,2.42,0x6841ab);
  b.b(-4.3,-3,-4.24,3.67,.38,3.67,GOLD);
  b.b(4.44,-3.1,-3.75,1.38,1.38,1.38,TEAL);
  star(b,.54,-3.6,-6.18,2.16,GOLD);
 }
 static void cat(Builder b){
  b.b(0,0,0,4.71,3.64,3.84,0x393263);
  b.b(0,1.6,0,4.34,.52,3.85,0x9362d1);
  face(b,-1.97,TEAL);
  for(int s:new int[]{-1,1}){
   b.b(s*1.54,-2,0,1.5,1.24,1.61,0x393263);
   b.b(s*1.89,-2.82,0,.76,.83,1.59,0x393263);
   b.b(s*1.61,-2.21,-.83,.72,.68,.18,PINK);
   b.b(s*1,2.51,-.42,1.24,1.47,1.89,0x29214b);
   b.b(s*1,3.1,-.48,1.25,.49,1.91,LILAC);
   for(int i=0;i<2;i++)b.b(s*2.36,.41+.42*i,-2,.96,.11,.14,LILAC);
  }
  star(b,0,-1.13,-2,1.1,GOLD);
  star(b,0,1.73,-2,1.42,GOLD);
  for(int i=0;i<6;i++)b.b(1.53+Math.min(i,3)*.65,2.47-Math.max(i-2,0)*.81,1.65,.91,1,.93,i==5?GOLD:LILAC);
 }
 private static final int PINE=0x104644,JADE=0x18b58b,MINT=0x82ffcf;
 static void horns(Builder b){
  band(b,PINE);
  for(int s:new int[]{-1,1}){
   for(int i=0;i<7;i++){
    double x=s*(3.52+Math.min(i,4)*.52),y=-1-i*.88,z=-1.85+i*.62;
    double w=2.15-i*.24;
    b.b(x,y,z,w,1.35,w+.32,i==0||i==4?GOLD:i==6?CREAM:i>3?MINT:JADE);
   }
   b.b(5.1*s,-4.28,-1.62,.92,1.8,1.18,JADE);
   b.b(5.1*s,-5.35,-1.94,.72,.84,.82,CREAM);
   for(int i=0;i<4;i++)b.b(s*(1.15+i*.8),-.64+i*.16,-4.96,.82,.38,.32,GOLD);
  }
  star(b,0,-.55,-5,3.1,GOLD);
  b.b(0,-.55,-5.28,1.05,1.2,.46,MINT);
 }
 static void bao(Builder b){
  b.b(0,0,0,4.6,3.55,3.8,JADE);
  b.b(0,1.94,.44,3.12,2.52,2.9,PINE);
  b.b(0,2,-1.05,1.96,2.23,.32,CREAM);
  b.b(0,.98,-2.12,2.57,1.14,1.22,MINT);
  for(int s:new int[]{-1,1}){
   b.b(s*1.27,-.32,-1.98,.65,.87,.23,DARK);
   b.b(s*1.27-.13,-.54,-2.12,.24,.25,.1,CREAM);
   b.b(s*.67,.76,-2.76,.29,.2,.1,PINE);
   b.b(s*1.47,-2,.31,.89,1.42,.97,GOLD);
   b.b(s*1.7,-2.9,.61,.58,.75,.66,CREAM);
   b.b(s*2.39,-1,.21,1.15,.84,1.77,MINT);
   b.b(s*1.51,2.92,-.43,1,1,1.88,JADE);
   for(int i=0;i<4;i++)b.b(s*(1.24+i*.54),1.22-.12*i*i,-2.45,.64,.34,.31,GOLD);
  }
  for(int i=0;i<5;i++)b.b(0,-1.78+i*.23,-1+i*.84,.78,1.22,1,MINT);
  star(b,0,2,-1.44,1.55,GOLD);
 }
 static void dragonWings(Builder b){
  for(int s:new int[]{-1,1}){
   b.part=s;
   for(int i=0;i<=15;i++){
    double x=s*(1.5+i),top=i<9?2-1.42*i:-10.78+(i-9)*.92;
    double bottom=8-i*.44-2.7*Math.sin(Math.PI*(i%5)/5);
    b.b(x,(top+bottom)/2,0,1.02,bottom-top,.55,i%5==0?PINE:i<5?0x117560:JADE);
    b.b(x,top,0,1.41,1.85,1.19,PINE);
    b.b(x,top-.54,-.54,1.24,1.16,.45,i%5==0?GOLD:MINT);
    b.b(x,bottom,0,1.1,.81,.82,i%5==0?GOLD:MINT);
   }
   for(int i=0;i<4;i++)b.b(s*(10.5+.47*i),-11-i,.1,1.6-.28*i,1.38,1.12,i<2?GOLD:CREAM);
   b.part=0;
  }
  star(b,0,2,-1,5,GOLD);
  b.b(0,2,-1.4,1.86,2.08,.72,MINT);
 }
 static void sky(Builder b){
  for(int i=0;i<16;i++){
   b.b(0,i+.5,0,10,1,.54,0x191733+0x050206*i);
   for(int s:new int[]{-1,1})b.b(4.69*s,i+.5,-.31,.48,1,.14,i%4==0?CREAM:LILAC);
  }
  for(int i=0;i<7;i++){
   double w=new double[]{2,4,6,6,6,4,2}[i];
   b.b(0,4.6+i,-.31,w,1,.15,i%3==0?0xaf78ed:0x814bc7);
  }
  for(int i=-4;i<=4;i++)b.b(i,7.6-i*.39,-.48,1.05,.55,.19,GOLD);
  star(b,-2.71,2.44,-.45,1.81,CREAM);star(b,2.31,12.41,-.45,2.67,TEAL);
  for(int i=0;i<9;i++)b.b(i-4,15.2-.26*Math.abs(i-4),-.4,1,.53,.15,LILAC);
 }
}
