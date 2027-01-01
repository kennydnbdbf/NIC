package snowrain.ui;
import snowrain.ui.Wearables.Builder;
import static snowrain.ui.CollectionsArt.*;

final class MoreArt {
 private static final int INK=0x202035,RED=0xe53b49,GOLD=0xffc545,WHITE=0xfff8e9,SEA=0x46cffa,
  NAVY=0x20357b,WOOD=0x894327,LEAF=0x78cd49,TEAL=0x19dbbd,PINK=0xff52c8,ICE=0xbaf8ff;
 private static final int[] SIDES={-1,1};
 static void build(Builder b,int id){
  switch(id){
   case 54 -> captain(b);
   case 55 -> parrot(b);
   case 56 -> chest(b);
   case 57 -> rain(b);
   case 58 -> frog(b);
   case 59 -> parasol(b);
   case 60 -> cobra(b);
   case 61 -> bastet(b);
   case 62,72 -> wings(b,id==62);
   case 63 -> visor(b);
   case 64 -> bot(b);
   case 65 -> jet(b);
   case 66 -> beanie(b);
   case 67 -> snowman(b);
   case 68 -> snowCape(b);
   case 69 -> sprout(b);
   case 70 -> top(b);
   case 71 -> guitar(b);
   case 73 -> capy(b);
   case 74 -> octopus(b);
  }
 }
 static void captain(Builder b){
  b.b(0,-1,0,9,2,9,RED);
  b.b(0,-2.8,0,8.5,2.4,8.5,INK);
  for(int s:SIDES)for(int i=-6;i<=6;i++){
   double h=2+Math.max(0,4-Math.abs(i));
   b.b(i,-h/2,s*4.6,1,h,.72,INK);
   b.b(i,-h,s*4.6,1,.48,.8,GOLD);
  }
  b.b(0,-3,-5,2.9,2.1,.3,WHITE);
  b.b(0,-1.7,-5,1.58,.65,.3,WHITE);
  for(int s:SIDES)b.b(s*.67,-3,-5.22,.65,.76,.2,INK);
 }
 static void parrot(Builder b){
  b.b(0,0,0,4,3.8,3.7,RED);
  b.b(0,2.15,0,3.34,2,3.3,GOLD);
  for(int s:SIDES){
   b.b(s*1.12,-.12,-1.91,1.56,1.72,.24,WHITE);
   b.b(s*1.12,-.17,-2.1,.68,.85,.19,INK);
   b.b(s*1.78,1.54,.4,.92,2.19,2.7,SEA);
   b.b(s*.8,3,.8,.93,2.45,1.2,NAVY);
  }
  b.b(0,.52,-2.41,1.31,1.22,1.24,GOLD);
  b.b(0,1.23,-2.65,.91,.64,.76,INK);
  for(int i=0;i<3;i++)b.b(0,-2.69+i*.33,i-.8,.84,1.7,1,i==0?GOLD:RED);
 }
 static void chest(Builder b){
  for(int i=0;i<5;i++)b.b(0,i*1.4-2,0,9.5,1.39,4,i%2==0?WOOD:0xb45d2a);
  b.b(0,-3,0,8.3,1,3.8,WOOD);
  for(int s:SIDES){
   b.b(s*3.47,.5,0,.81,7.83,4.24,GOLD);
   b.b(0,.62+s*3.44,0,10,.63,4.32,INK);
   b.b(s*3.47,2,-2.25,.4,.4,.24,WHITE);
  }
  b.b(0,-.43,0,10,.58,4.56,INK);
  b.b(0,-.2,-2.4,2.23,2.53,.61,GOLD);
  b.b(0,-.2,-2.78,.57,1.06,.22,INK);
  for(int i=-2;i<=2;i++)b.b(i*1.24,-3.66,0,1.1,i%2==0?1.65:2.39,1.4,i==0?TEAL:GOLD);
 }
 static void rain(Builder b){
  for(int i=0;i<4;i++)b.b(0,-.48-i,0,12-i*1.54,1.04,12-i*1.54,i==1?0xf69920:GOLD);
  b.b(0,-.09,0,12.42,.42,12.42,0xffe87d);
  b.b(0,-4.21,0,6,.68,6,GOLD);
  for(int s:SIDES)b.b(s*1.53,-2.57,-4.52,.68,1,.36,INK);
  b.b(0,-1.9,-4.91,1.97,.64,1.58,0xff7127);
 }
 static void frog(Builder b){
  b.b(0,0,0,5,3.13,3.85,LEAF);
  b.b(0,1.65,.24,3.85,2.11,3.3,0x469844);
  b.b(0,1.7,-1.27,2.84,1.87,.67,0xd4f69a);
  for(int s:SIDES){
   b.b(s*1.41,-1.64,-.82,1.94,1.93,2.27,LEAF);
   b.b(s*1.41,-1.63,-2.04,1.4,1.42,.28,WHITE);
   b.b(s*1.41,-1.63,-2.24,.78,.94,.18,INK);
   b.b(s*1.75,.41,-2,.75,.32,.21,PINK);
   b.b(s*1.83,2.25,-.28,1.47,1.23,2.85,LEAF);
   b.b(s*.74,.17,-2,.25,.32,.22,INK);
  }
  b.b(0,.42,-2,1.63,.19,.23,INK);
 }
 static void parasol(Builder b){
  b.b(0,3,0,.64,12,.64,WOOD);
  b.b(-.81,8.87,0,2.24,.73,.77,GOLD);
  b.b(-1.61,8.18,0,.72,1.57,.79,GOLD);
  for(int i=-7;i<=7;i++){
   double h=6.7-i*i*.112;
   b.b(i,-1-h/2,0,1.02,h,1.3,Math.abs(i)%4<2?SEA:0x387de2);
   b.b(i,-1-h,0,1.04,.59,1.43,ICE);
   b.b(i,-1+.48*Math.cos(i*1.57),0,1.04,1.25,1.46,WHITE);
   if(i%3==0)b.b(i,1.63+Math.abs(i)*.27,0,.64,1.34,.66,SEA);
  }
  b.b(0,-8.25,0,.61,1.39,.66,GOLD);
  star(b,0,-4.5,-.88,3.41,WHITE);
 }
 static void cobra(Builder b){
  band(b,GOLD);
  for(int s:SIDES){
   for(int i=0;i<6;i++)b.b(s*4.77,i*.83,.4,1.28,.84,7.85-i*.57,i%2==0?NAVY:GOLD);
   b.b(s*1.19,-2.75,-4.92,1.56,3.51,.92,GOLD);
   b.b(s*.65,-4.4,-5.96,.43,.48,.33,TEAL);
  }
  b.b(0,-2.67,-5.22,1.43,4.71,.89,NAVY);
  b.b(0,-4.43,-5.54,1.89,1.42,1.17,GOLD);
  star(b,0,-.5,-5.77,2.43,TEAL);
 }
 static void bastet(Builder b){
  b.b(0,0,0,4.54,3.62,3.73,INK);
  b.b(0,2.06,0,3.32,2.55,3.12,NAVY);
  for(int s:SIDES){
   for(int i=0;i<3;i++)b.b(s*(1.41+i*.21),-2-i*.6,0,1.56-i*.47,.78,1.6,i==2?GOLD:INK);
   b.b(s*1.15,-.15,-1.96,1.38,.67,.26,TEAL);
   b.b(s*1.15,-.15,-2.14,.28,.7,.13,INK);
   b.b(s*.92,3.2,-.77,1.18,.74,2.17,GOLD);
   for(int i=0;i<2;i++)b.b(s*1.87,.57+i*.4,-1.93,1.42,.14,.15,GOLD);
  }
  b.b(0,.54,-2,.59,.36,.33,GOLD);
  b.b(0,1.68,0,4.1,.65,3.9,GOLD);
  star(b,0,1.86,-2.16,1.91,TEAL);
 }
 static void wings(Builder b,boolean scarab){
  for(int s:SIDES){
   b.part=s;
   for(int i=0;i<15;i++){
    double x=s*(i+1.5),y=scarab?1-.56*i:-8+Math.abs(i-8)*1.13;
    double bottom=scarab?y+2+8*Math.sin((i+1)*Math.PI/16):6-.23*i-3.24*Math.sin(i%5*Math.PI/5);
    int c=scarab?(i%3==0?NAVY:TEAL):(i%5==0?INK:0x643495);
    b.b(x,(y+bottom)/2,0,1.04,bottom-y,.64,c);
    b.b(x,y,0,1.23,1.37,1.11,scarab?GOLD:INK);
    b.b(x,bottom,0,1.07,.72,.78,scarab?GOLD:0xb16afb);
    if(scarab)b.b(x,y+1.31,-.42,1.02,.72,.31,ICE);
   }
   if(!scarab)b.b(s*9.5,-9,0,1.15,2.12,1,WHITE);
   b.part=0;
  }
  b.b(0,1.6,0,3.25,4.52,1.65,scarab?GOLD:INK);
  star(b,0,1.41,-1.11,3,scarab?TEAL:0xd685ff);
 }
 static void visor(Builder b){
  band(b,INK);
  b.b(0,.84,-4.95,10,2.88,1.1,INK);
  for(int s:SIDES){
   b.b(s*4.86,.42,-2.36,1.42,3.54,3.34,0x5638a1);
   b.b(s*5.64,.42,-2.36,.34,2,2,s<0?PINK:SEA);
   for(int i=0;i<5;i++)b.b(s*(i+.48),1.2-.19*i,-5.62,.92,.79,.32,s<0?PINK:SEA);
  }
  b.b(0,2.17,-5.48,9.79,.27,.39,0x9369ff);
 }
 static void bot(Builder b){
  b.b(0,0,0,4.91,3.71,3.41,WHITE);
  b.b(0,0,-1.78,4.31,2.98,.54,INK);
  for(int s:SIDES){
   b.b(s*.97,0,-2.15,.62,1.22,.31,SEA);
   b.b(s*2.52,0,0,.73,1.85,1.98,PINK);
   b.b(s*1.72,2.54,.18,.88,1.13,1.38,0x7360ff);
  }
  b.b(0,2.33,0,2.26,1.32,2.21,INK);
  b.b(0,3.09,0,1.61,.39,1.61,SEA);
  b.b(0,-2.58,0,.3,1.62,.3,INK);
  b.b(0,-3.39,0,.93,.93,.93,PINK);
 }
 static void jet(Builder b){
  b.b(0,0,0,6.42,6.6,2.59,INK);
  for(int s:SIDES){
   int c=s<0?PINK:SEA;
   b.b(s*3.2,0,0,3.47,8,3.35,0x574796);
   b.b(s*3.2,-4.24,0,2.54,1.29,2.62,WHITE);
   b.b(s*3.2,4.21,0,3.93,1.47,3.84,INK);
   for(int i=0;i<3;i++){
    b.b(s*3.2,-2.69+i*1.28,-1.77,2.44,.52,.33,c);
    b.b(s*3.2,5.48+i*.96,0,2.78-i*.89,1.19,2.78-i*.89,i==0?ICE:c);
   }
  }
  star(b,0,0,-1.69,3.18,ICE);
 }
 static void beanie(Builder b){
  b.b(0,-.26,0,10,1.79,10,WHITE);
  for(int i=0;i<4;i++)b.b(0,-1.59-i,0,9-i,1.05,9-i,i==1?0xad1d43:RED);
  for(int i=-4;i<=4;i+=2)b.b(i,-.23,-5.08,.41,1.65,.21,0xc3e6ee);
  b.b(0,-6,0,3.14,2.61,3.14,WHITE);
  star(b,0,-2.54,-4.73,2.54,WHITE);
 }
 static void snowman(Builder b){
  b.b(0,-.59,0,3.94,3.22,3.62,WHITE);
  b.b(0,2,0,4.29,2.64,4.02,ICE);
  b.b(0,.97,0,4.64,.81,4.21,RED);
  b.b(1.3,1.94,-2.18,.82,2,.36,RED);
  b.b(0,-2.34,0,4.45,.49,4.12,INK);
  b.b(0,-3.05,0,2.92,1.34,2.76,NAVY);
  for(int s:SIDES){
   b.b(s*.95,-.84,-1.87,.58,.68,.26,INK);
   b.b(s*2.51,1.78,0,1.6,.38,.43,WOOD);
  }
  b.b(0,-.23,-2.36,.59,.56,1.27,0xff842e);
  for(int i=0;i<2;i++)b.b(0,1.84+i*.84,-2.12,.47,.47,.28,INK);
 }
 static void snowCape(Builder b){
  for(int i=0;i<16;i++)b.b(0,i+.5,0,10,1,.6,0x202c77+i*0x030702);
  for(int s:SIDES){
   b.b(s*4.77,8,-.35,.41,16,.22,ICE);
   for(int i=-3;i<=3;i++)b.b(i,7+s*i,-.41,.84,.84,.23,WHITE);
   b.b(0,7+s*4,-.41,2.66,.61,.26,ICE);
  }
  b.b(0,7,-.42,.71,10,.31,WHITE);
  b.b(0,7,-.42,8,.71,.31,WHITE);
  for(int i=-4;i<=4;i++)b.b(i,14.86,-.39,1.02,i%2==0?2.23:1,.25,ICE);
 }
 static void sprout(Builder b){
  b.b(0,-1.71,0,.73,3.62,.72,0x429747);
  for(int s:SIDES)for(int i=0;i<4;i++){
   double y=-3-i*(s<0?.35:.71);
   b.b(s*(i+.62),y,0,1.32,1.02,i==0||i==3?1.64:3.39,s<0?LEAF:0x47b76b);
   b.b(s*(i+.62),y-.56,0,1.13,.22,.33,0xc0f878);
  }
 }
 static void top(Builder b){
  b.b(0,-.49,0,11.31,.91,11.31,INK);
  b.b(0,-3.85,0,7.66,6.41,7.66,0x353149);
  b.b(0,-7.16,0,8.07,.51,8.07,INK);
  b.b(0,-1.99,0,7.88,1.84,7.88,0x922453);
  b.b(0,-2,-4,2.22,1.69,.36,GOLD);
  b.b(0,-2,-4.26,1.38,.88,.25,INK);
 }
 static void guitar(Builder b){
  b.b(-2,3,0,5.6,5.57,1.52,RED);
  b.b(-3,4,0,5.65,5.11,1.54,0xad1744);
  b.b(-2.39,3.24,-.88,3.1,3.34,.33,WHITE);
  for(int i=0;i<12;i++){
   double x=i*.74-2.29,y=3.24-i*.91;
   b.b(x,y,-1.14,1.94,1.28,.54,i>9?RED:INK);
   b.b(x,y,-1.48,.57,1.12,.22,i%2==0?GOLD:WHITE);
   if(i>9)for(int s:SIDES)b.b(x+s*1.19,y,0,.61,.63,2.44,GOLD);
  }
 }
 static void capy(Builder b){
  b.b(0,0,0,4.54,3.56,4.43,0xc48a53);
  b.b(0,.64,-2.4,2.61,1.81,1.51,0x8e573b);
  b.b(0,1.95,.38,4,2.03,3.76,0xb67543);
  for(int s:SIDES){
   b.b(s*1.54,-.27,-2.3,.73,.27,.22,INK);
   b.b(s*.49,.34,-3.21,.33,.31,.21,INK);
   b.b(s*1.62,-1.99,.53,.83,.97,.86,WOOD);
   for(int z:SIDES)b.b(s*1.27,3,z*1.24+.32,1,.76,1,WOOD);
  }
  b.b(0,-2.45,0,1.92,1.53,1.94,0xff8a21);
  b.b(.45,-3.29,0,1.02,.35,.77,LEAF);
 }
 static void octopus(Builder b){
  b.b(0,-.14,0,4.62,3.97,4.21,0xfa76a9);
  b.b(0,-2.33,0,3.54,.69,3.22,0xff9ecb);
  face(b,-2.18,INK);
  for(int i=0;i<8;i++){
   double a=i*Math.PI/4;
   for(int j=0;j<3;j++){
    double r=1.56+j*.57;
    b.b(Math.cos(a)*r,1.98+(j==1?.69:0)+.41*(i%2),Math.sin(a)*r,1.15,1.2,1.15,j==2?0xffabcd:0xdc427f);
   }
  }
 }
}
