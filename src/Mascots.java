package snowrain.ui;
import snowrain.ui.Wearables.Builder;

final class Mascots {
 static void build(Builder b,int id){
  switch(id){
   case 28 -> axolotl(b);
   case 29 -> penguin(b);
   case 30 -> wither(b);
   case 31 -> crown(b);
   case 32 -> cape(b);
  }
 }
 static final int INK=0x171421,LIGHT=0x393549,WHITE=0xfffaff,ROSE=0xff8cae,PURPLE=0xbc86ff;
 static void skull(Builder b,double x,double y,double z,double size){
  double d=size*.5;
  b.b(x,y,z,size,size,size,0x23212c);
  b.b(x,y-d*.83,z-d*.1,size*1.01,.26*d,size*.87,LIGHT);
  b.b(x-d*.48,y-d*.62,z-d,.64*d,.33*d,.035,0x302e3c);
  b.b(x+d*.53,y-d*.81,z-d,.45*d,.34*d,.036,INK);
  b.b(x,y+d*.81,z-d*.01,size*1.01,.32*d,size*.995,INK);
  for(int s:new int[]{-1,1}){
   b.b(x+s*.53*d,y+.04*d,z-d-.03,.46*d,.23*d,.09,WHITE);
   b.b(x+s*.7*d,y+.37*d,z-d-.04,.27*d,.15*d,.1,ROSE);
   b.b(x+s*.65*d,y+.34*d,z-d-.097,.09*d,.08*d,.04,0xffdfea);
   b.b(x+s*.99*d,y-.24*d,z+.15*d,.06*d,.5*d,.58*d,LIGHT);
  }
  b.b(x,y+.61*d,z-d-.04,d,.13*d,.1,WHITE);
 }
 static void wither(Builder b){
  b.b(0,.23,.19,5.9,.61,.8,INK);
  b.b(0,1.56,0,.7,3.8,.73,0x25212e);
  for(int i=0;i<3;i++){
   b.b(0,1+i*.7,0,3.05-.24*i,.45,.6,LIGHT);
   b.b(0,1.1+i*.7,-.31,.69,.32,.11,INK);
  }
  b.b(0,3.57,0,.43,.72,.44,LIGHT);
  skull(b,0,-1.34,-.42,2.88);
  for(int s:new int[]{-1,1}){
   b.part=s;
   skull(b,s*2.52,-.72,.05,1.85);
  }
  b.part=0;
 }
 static void crown(Builder b){
  for(int s:new int[]{-1,1}){
   b.b(0,-.16,4.6*s,9.7,1.14,.6,INK);
   b.b(4.6*s,-.16,0,.6,1.14,9.6,INK);
   b.b(0,.31,4.62*s,9.71,.19,.63,PURPLE);
   b.b(4.62*s,.31,0,.63,.19,9.71,PURPLE);
   for(int k:new int[]{-1,1}){
    b.b(4.35*s,-1.2,4.35*k,1.13,2.2,1.13,LIGHT);
    b.b(4.35*s,-2.53,4.35*k,.69,.69,.69,ROSE);
   }
   skull(b,s*2.39,-1.13,-4.7,1.47);
  }
  skull(b,0,-1.76,-4.89,2.37);
  b.b(0,-3.38,-4.89,.52,.52,.52,WHITE);
 }
 static void cape(Builder b){
  b.b(0,8,0,10,16,.47,INK);
  for(int s:new int[]{-1,1}){
   b.b(s*4.68,8,-.25,.54,16,.08,PURPLE);
   b.b(s*4.19,7.23,-.25,.14,14.4,.09,LIGHT);
   for(int i=0;i<4;i++)b.b(s*(3.92-i),14.9-i*.34,-.29,1.04,.46,.12,ROSE);
   b.b(s*3.47,2,-.33,1.13,.25,.13,WHITE);
   b.b(s*3.47,2,-.33,.25,1.17,.13,WHITE);
  }
  b.b(0,15.77,-.27,10,.4,.11,0x7d529c);
  b.b(0,7.37,-.32,6.6,.47,.12,PURPLE);
  b.b(0,9.59,-.34,.73,5.27,.12,0xe5ccff);
  for(int i=0;i<3;i++)b.b(0,8.52+i*.98,-.38,3.45-i*.49,.48,.12,PURPLE);
  for(int s=-1;s<=1;s++){
   double x=s*2.62,y=s==0?4.79:5.86,d=s==0?1.52:1.04;
   b.b(x,y,-.35,2*d,2*d,.14,0xd4a8ff);
   b.b(x,y,-.46,1.75*d,1.75*d,.13,LIGHT);
   for(int k:new int[]{-1,1}){
    b.b(x+k*.46*d,y,-.57,.43*d,.22*d,.11,WHITE);
    b.b(x+k*.63*d,y+.33*d,-.57,.31*d,.19*d,.11,ROSE);
   }
   b.b(x,y+.58*d,-.57,.83*d,.15*d,.11,WHITE);
  }
 }
 static void axolotl(Builder b){
  b.b(0,0,0,4.7,3.1,3.55,0xffb6c8);
  b.b(0,1.37,0,4.62,.65,3.59,0xffe6dc);
  b.b(0,.08,-1.82,.74,.19,.15,0x943858);
  b.b(0,-1.59,0,1.45,.16,2.71,0xff8bad);
  b.b(0,.34,2.62,2.9,1.7,2.15,0xff88a6);
  b.b(0,.33,4.37,.7,2.01,2.06,0xffb4ca);
  for(int s:new int[]{-1,1}){
   b.b(s*1.35,-.1,-1.83,.56,.63,.17,INK);
   b.b(s*1.35-.1,-.28,-1.94,.22,.23,.1,WHITE);
   b.b(s*1.61,.46,-1.85,.54,.24,.17,0xf56b97);
   b.b(s*1.12,1.83,1.48,.61,.71,1.55,0xff9aae);
   b.part=s;
   for(int i=-1;i<=1;i++){
    b.b(s*2.64,i*.86,.11,1.1,.37,.48,0xce456f);
    b.b(s*3.25,i*1.23,.11,.69,.67,.67,0xff6694);
    b.b(s*3.41,i*1.49-.16,.11,.35,.36,.71,0xffadc9);
   }
  }
  b.part=0;
 }
 static void penguin(Builder b){
  b.b(0,.82,0,3.95,3.9,3.61,0x243450);
  b.b(0,1.4,-1.7,3.04,2.29,.49,0xfff8ec);
  b.b(0,-1.44,0,4.28,3.32,3.89,0x293d59);
  b.b(0,-.71,-1.92,3.96,1.37,.25,WHITE);
  b.b(0,-.72,-2.27,1.1,.51,.75,0xffb32a);
  b.b(0,-.02,0,4.31,.57,4.08,0x4abde1);
  b.b(1.09,.85,-2.01,.83,1.61,.36,0x389cd7);
  b.b(1.09,1.23,-2.22,.84,.27,.11,WHITE);
  for(int s:new int[]{-1,1}){
   b.b(s*1.07,-1.53,-1.93,1.63,1.22,.21,WHITE);
   b.b(s*1.07,-1.35,-2.09,.51,.61,.17,INK);
   b.b(s*1.07-.08,-1.54,-2.19,.17,.2,.08,WHITE);
   b.b(s*1.49,-.77,-2.08,.54,.26,.1,ROSE);
   b.b(s*1.04,2.85,-.76,1.36,.41,2.18,0xffb540);
   b.part=s;
   b.b(s*2.16,.91,0,.79,1.94,1.85,0x172637);
   b.b(s*2.4,1.95,0,.54,.49,1.38,0x293d59);
   b.part=0;
  }
 }
}
