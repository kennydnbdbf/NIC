package snowrain.ui;

import snowrain.ui.Wearables.Builder;

final class ForestPets {
 private static final int EYE=0x150f21,GLINT=0xfff9ec,CREAM=0xffebc5;

 static void build(Builder b,int id){
  switch(id){
   case 12,13 -> bear(b,id==12);
   case 14 -> panda(b);
   case 15 -> owl(b);
  }
 }

 private static void eye(Builder b,double x,double y,double z){
  b.b(x,y,z,.61,.8,.16,EYE);
  b.b(x-.085,y-.19,z-.094,.25,.25,.08,GLINT);
 }

 private static void bear(Builder b,boolean black){
  int fur=black?0x303040:0xae5d37,shade=black?0x20202f:0x783c2b;
  int edge=black?0x494958:0xd98b52,inner=black?0x976378:0xffbb87;
  int snout=black?0xe5c1a7:0xffda98;
  // Rounded crown, broad cheeks and a little pom tail.
  b.b(0,1.56,.54,3.55,2.52,3.13,shade);
  b.b(0,1.82,2.29,1.04,1.02,.92,edge);
  b.b(0,-.38,0,4.87,3.56,4.08,fur);
  b.b(0,-2.28,0,4.14,.36,3.56,fur);
  b.b(0,-.11,0,5.25,2.3,3.65,fur);
  for(int s=-1;s<=1;s+=2){
   b.b(1.95*s,-2.23,-.26,1.76,1.35,1.08,shade);
   b.b(1.95*s,-2.27,-.28,1.18,1.88,1.02,fur);
   b.b(1.95*s,-2.34,-.84,.93,.87,.17,inner);
   b.b(1.95*s,-2.77,-.88,.59,.22,.15,black?0xffafbf:CREAM);
   b.b(1.34*s,-1.26,-2.08,.54,.22,.15,black?0xd89e79:0xffbd70);
   eye(b,1.35*s,-.47,-2.1);
   b.b(1.79*s,.23,-2.085,.76,.27,.15,black?0xff91ad:0xff9368);
   // Sitting feet with contrasting soles and pads.
   b.b(1.13*s,2.65,-.66,1.36,1.24,1.98,fur);
   b.b(1.13*s,2.68,-1.68,1.08,.99,.14,shade);
   b.b(1.13*s,2.85,-1.78,.56,.35,.12,inner);
   for(int a=-1;a<=1;a++)b.b(1.13*s+a*.30,2.47+.065*Math.abs(a),-1.78,.185,.21,.11,inner);
  }
  b.b(0,.39,-2.24,1.93,1.05,.59,snout);
  b.b(0,.38,-2.28,1.35,1.38,.54,snout);
  b.b(0,.025,-2.63,.8,.43,.27,EYE);
  b.b(-.14,-.07,-2.78,.25,.095,.07,0x806252);
  b.b(0,.365,-2.57,.14,.38,.12,EYE);
  for(int s=-1;s<=1;s+=2)b.b(.22*s,.56,-2.57,.37,.135,.11,EYE);
  if(black){
   // A sapphire scarf with a star pin, trailing over the right shoulder.
   b.b(0,1.51,.1,3.99,.64,3.89,0x3866bd);
   b.b(0,1.34,.08,4.03,.22,3.98,0x70cfff);
   b.b(-1.22,2.23,2.04,.83,1.58,.35,0x3866bd);
   b.b(-1.22,2.74,2.05,.86,.27,.38,0x70cfff);
   b.b(0,1.74,-2,.39,1.17,.25,0xffbb36);
   b.b(0,1.73,-2.03,1.08,.43,.24,0xffd354);
   b.b(0,1.73,-2.19,.41,.42,.13,0xfff5ac);
   for(int s=-1;s<=1;s+=2)b.b(1.91*s,1.94,-1.08,.92,1.33,1.15,fur);
  }else{
   // Honey jar, glazed rim and drips. A sprout makes this cub easy to spot from behind.
   b.b(0,-2.68,.17,.22,.58,.24,0x628237);
   b.b(-.41,-2.85,.13,.8,.34,.63,0x8bc446);
   b.b(.4,-3.04,.12,.77,.44,.66,0xbeec56);
   b.b(0,1.98,-1.8,1.95,1.15,1.45,0xb85b22);
   b.b(0,2.09,-2.3,1.96,.55,.49,0xffb837);
   b.b(0,1.35,-1.91,2.07,.31,1.64,0xffda49);
   b.b(.42,1.62,-2.73,.34,.58,.19,0xffda49);
   b.b(-.4,1.48,-2.73,.45,.28,.18,0xffef87);
   for(int s=-1;s<=1;s+=2){
    b.b(1.74*s,1.75,-.87,1.13,1.09,1.79,shade);
    b.b(1.37*s,1.82,-1.99,1.04,.97,1.21,edge);
   }
  }
 }

 private static void panda(Builder b){
  int russet=0xc64624,orange=0xfa7835,dark=0x422337;
  b.b(0,1.62,.45,3.72,2.07,3.46,dark);
  b.b(0,-.37,0,4.79,3.36,3.98,russet);
  b.b(0,-1.88,0,4.21,.83,3.86,orange);
  for(int s=-1;s<=1;s+=2){
   b.b(1.72*s,-2.37,0,1.51,1.55,1.15,CREAM);
   b.b(1.92*s,-3.24,0,.98,.44,1.05,CREAM);
   b.b(1.78*s,-2.49,-.59,.88,1,.28,dark);
   b.b(2.27*s,.29,-.18,.92,1.26,3.47,CREAM);
   b.b(1.9*s,.58,-1.99,1.04,1.08,.31,CREAM);
   b.b(1.16*s,.88,-2.1,.68,.49,.21,CREAM);
   b.b(1.55*s,-1.33,-2.02,.91,.46,.24,CREAM);
   b.b(1.12*s,-1.13,-2.04,.42,.38,.23,CREAM);
   b.b(1.33*s,-.23,-2.09,1.05,1,.21,0x6a2d2b);
   eye(b,1.29*s,-.28,-2.23);
   b.b(1.93*s,.45,-2.2,.64,.27,.15,0xff9a81);
   b.b(1.06*s,2.41,-.94,1.16,1.47,1.54,dark);
   b.b(1.04*s,2.51,1.69,1.19,1.2,1.39,0x623338);
  }
  b.b(0,.56,-2.22,1.62,.98,.58,CREAM);
  b.b(0,.19,-2.56,.68,.42,.27,EYE);
  b.b(0,.78,-2.56,.36,.19,.15,0xe96577);
  b.b(0,1.47,-.15,3.93,.44,3.25,0x228d87);
  b.b(0,1.64,-1.91,.73,.68,.42,0x71fae0);
  for(int k=0;k<6;k++){
   double size=k==5?1.18:1.55;
   b.b(-.29-k*.72,1.98-Math.max(0,k-2)*.84,2.45+k*.09,size,size-.1,1.58,
       k==5?CREAM:k%2==0?russet:0xff9b54);
  }
 }

 private static void owl(Builder b){
  int pearl=0xf5fbff,blue=0xa9bad9,slate=0x536488;
  b.b(0,1.12,.33,3.47,3.46,3.18,blue);
  b.b(0,1.42,-.22,3.15,2.48,2.92,pearl);
  b.b(0,-.85,0,4.65,3.81,3.71,pearl);
  b.b(0,-2.82,0,3.68,.46,3.14,blue);
  b.b(0,0,-2.35,.72,.68,.69,0xffbb28);
  b.b(0,.41,-2.32,.42,.33,.52,0xd78b25);
  b.b(0,1.11,0,3.69,.55,3.68,0x5667ae);
  b.b(0,1.23,-1.93,.73,.71,.36,0xf5c553);
  b.b(0,1.23,-2.14,.44,.43,.17,0x75eeff);
  for(int s=-1;s<=1;s+=2){
   b.b(1.08*s,-.86,-1.93,2.03,2.08,.29,blue);
   b.b(1.08*s,-.86,-2.1,1.7,1.69,.21,0xffc33e);
   b.b(1.08*s,-.86,-2.24,1.2,1.31,.2,EYE);
   b.b(1.08*s-.23,-1.19,-2.38,.47,.47,.14,GLINT);
   b.b(1.09*s+.29,-.59,-2.37,.19,.2,.11,0xa9e6ff);
   b.b(1.78*s,-1.97,-2.11,1.25,.48,.46,pearl);
   b.b(.81*s,-1.79,-2.13,.91,.42,.43,pearl);
   b.b(1.53*s,.38,-1.93,.77,.31,.23,0xff9fb2);
   b.b(1.32*s,-2.87,.42,.56,.46,.69,slate);
   b.b(.66*s,1.96,-1.75,.48,.26,.23,blue);
   b.b(.81*s,2.81,-.78,1.09,.55,1.19,0xf4af32);
   b.b(.64*s,2.28,2.07,.99,.48,1.85,slate);
   b.part=s;
   for(int k=0;k<3;k++){
    double x=s*(2.13+k*.66),y=.11+k*.39;
    b.b(x,y,.23,.84,1.01,2.51-.35*k,pearl);
    b.b(x,y+.51,.42,.8,.42,2.38-.36*k,blue);
    b.b(x,y+.76,.45,.79,.22,2.3-.35*k,slate);
   }
   b.part=0;
  }
 }
}
