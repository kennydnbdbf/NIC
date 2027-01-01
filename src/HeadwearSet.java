package snowrain.ui;

// Head space uses model pixels. Negative Y points up and negative Z faces forward.
final class HeadwearSet {
 private static final int CREAM=0xfff1d6,INK=0x29233a,GOLD=0xffc653,ICE=0xeaffff;
 static void build(Wearables.Builder b,int id){
  switch(id){
   case 16 -> calico(b);
   case 17 -> mushroom(b);
   case 18 -> antlers(b);
   case 19 -> crown(b);
   case 20 -> headset(b);
   case 21 -> shrine(b);
  }
 }

 private static void calico(Wearables.Builder b){
  int ginger=0xf69649,dark=0x524356,pink=0xf6929a;
  // Curled body, mottled back and a striped tail wrapped around the haunch.
  b.b(.4,-1.34,.9,6.12,2.88,4.56,CREAM);
  b.b(.94,-2.62,1.19,4.81,.94,3.54,ginger);
  b.b(-1.6,-2.34,1.62,2.4,1.18,3.25,dark);
  b.b(2.42,-1.71,2.76,2.21,2.12,1.08,ginger);
  b.b(.58,-1,3.35,4.48,1.44,1.04,dark);
  b.b(2.88,-1,3.11,1.37,1.43,1.27,ginger);
  for(int j=0;j<4;j++)b.b(3.64,-.83,2.3-j,1.19,1.3,1,j%2==0?0xc36939:ginger);
  b.b(3.38,-.74,-1.6,1.53,1.26,1.12,CREAM);
  b.b(2.69,-.74,-2.47,1.65,1.22,1.12,CREAM);
  double x=-.94;
  b.b(x,-2.14,-2.38,4.93,3.08,3.65,CREAM);
  b.b(x-1.42,-3.29,-2.75,2.17,.92,3.01,dark);
  b.b(x+1.55,-3.44,-2.5,1.9,.8,3.51,ginger);
  for(int s=-1;s<=1;s+=2){
   double ear=x+s*1.72;
   int fur=s<0?dark:ginger;
   b.b(ear,-4,-2.56,1.49,1.33,1.37,fur);
   b.b(ear+.29*s,-4.88,-2.56,.91,.53,1.32,fur);
   b.b(ear,-4.02,-3.27,.78,.85,.14,pink);
   b.b(x+s*1.26,-.46,-3.74,1.47,1.06,1.77,0xffdfb8);
   b.b(x+s*1.26,-.43,-4.45,1.51,.94,.46,CREAM);
   b.b(x+s*1.22,-1.96,-4.25,.99,.23,.19,INK);
   b.b(x+s*1.81,-2.15,-4.24,.24,.31,.16,INK);
   b.b(x+s*1.84,-1.47,-4.25,.76,.27,.12,pink);
  }
  b.b(x,-1.53,-4.33,.48,.28,.22,0xbb596b);
  b.b(x,-1.29,-4.29,.19,.23,.2,dark);
 }

 private static void mushroom(Wearables.Builder b){
  int cherry=0xe63742,spot=0xfff6df;
  // Each cross section has clipped corners, with a pale underside visible from below.
  double[][] layers={{-.31,1.01,10.6,8.2},{-1.04,.47,12.7,9.3},{-1.73,.91,12.75,9.35},
                     {-2.92,1.47,11,8.3},{-4.25,1.19,8.5,6.1},{-5.22,.75,5.51,4.21}};
  int[] tint={0xffdfa0,0xffedcb,0xae243e,cherry,0xf64b47,0xff6d55};
  int i=0;
  for(double[] row:layers){
   double y=row[0],h=row[1],w=row[2],d=row[3];
   b.b(0,y,0,w,h,d,tint[i]);
   for(int s=-1;s<=1;s+=2)b.b(0,y,s*(d+w)/4,d,h,(w-d)/2,tint[i]);
   i++;
  }
  for(int s=-1;s<=1;s+=2){
   b.b(1.95*s,-2.91,5.52*s,2.19,1.35,.17,spot);
   b.b(-3.31*s,-2.67,5.51*s,1.12,.91,.16,spot);
   b.b(5.52*s,-2.83,-2*s,.18,1.17,1.39,spot);
   b.b(5.52*s,-3.14,2.49*s,.15,.93,1.22,spot);
   b.b(4.29*s,-4.1,.4*s,.16,.91,2.04,spot);
   b.b(-.95*s,-4.16,4.26*s,1.56,1.02,.16,spot);
   b.b(1.62*s,-5.62,1.03*s,1.47,.15,1.5,spot);
   b.b(5.11*s,-.69,-2.71,1.41,.63,1.2,0x679544);
   b.b(5.69*s,-.1,-2.82,.88,.79,.78,0xa8d859);
   b.b(5.58*s,.59,-2.78,.41,.62,.47,0x4f7449);
  }
  b.b(-.71,-5.63,1.56,1.24,.13,.98,spot);
 }

 private static void antlers(Wearables.Builder b){
  b.b(0,-.1,.37,7.04,.56,1.11,0x346ab0);
  for(int s=-1;s<=1;s+=2){
   b.b(s*3.1,-.28,.37,2.31,.86,2.31,0x274686);
   b.b(s*3.4,-.79,.37,1.96,.45,1.95,0x76e7ff);
   // Stepped beams sweep behind the head. Each tine has a frost-white cap.
   for(int i=0;i<5;i++){
    double x=s*(3.74+i*.99),y=-1.38-i*.69,z=.35+i*.41;
    b.b(x,y,z,1.29,1.46,1.38,i<2?0x438de3:0x5bc7f7);
    b.b(x,y-.23,z-.68,1.13,.53,.2,0xabf8ff);
    if(i%2==1)continue;
    double h=i==2?3.11:1.75;
    b.b(x,y-.65-h*.5,z,.97,h,1.07,0x81edff);
    b.b(x+s*.18,y-.69-h,z,.68,.85,.78,ICE);
    b.b(x+s*.32,y-1.27-h,z,.41,.44,.49,0xffffff);
   }
   b.b(s*8.46,-5.04,2.25,1.05,1.26,1.09,0x87f1ff);
   b.b(s*9.04,-5.81,2.63,.69,.97,.79,ICE);
   b.b(s*4.29,-.48,-.77,2.14,.55,.42,0x9beaff);
   b.b(s*4.29,-.48,-.77,.55,2.14,.41,0x9beaff);
   b.b(s*4.29,-.48,-1.03,.86,.86,.34,ICE);
   b.b(s*4.29,-.48,-1.25,.44,.44,.17,0x3e96f5);
  }
 }

 private static void crown(Wearables.Builder b){
  int onyx=0x211c35,metal=0x403355,gem=0xa858ff;
  for(int s=-1;s<=1;s+=2){
   for(int axis=0;axis<2;axis++){
    double x=axis==0?0:4.71*s,z=axis==0?4.71*s:0;
    b.b(x,-.56,z,axis==0?10.16:.76,1.88,axis==0?.76:8.66,onyx);
    for(double y:new double[]{.3,-1.39})
     b.b(x,y,z,axis==0?10.27:.88,.29,axis==0?.88:8.62,GOLD);
    b.b(x,-2.32,z,axis==0?2.45:.84,2.03,axis==0?.84:2.45,metal);
    b.b(x,-3.78,z,axis==0?1.44:.83,1.02,axis==0?.83:1.44,onyx);
    b.b(x,-4.59,z,.76,.74,.76,GOLD);
    b.b(x*1.09,-1.83,z*1.09,axis==0?1.84:.32,1.94,axis==0?.32:1.84,GOLD);
    b.b(x*1.13,-1.83,z*1.13,axis==0?1.31:.33,1.47,axis==0?.33:1.31,gem);
    b.b(x*1.17,-2.18,z*1.17,.49,.5,.49,0xffe6ff);
    for(int q=-1;q<=1;q+=2){
     double a=axis==0?q*2.58:x,d=axis==0?z:q*2.58;
     b.b(a,-1.81,d,.87,.8,.87,metal);
     b.b(a,-2.36,d,.43,.48,.43,0xf7af49);
     b.b(a*1.07,-.56,d*1.07,.69,.67,.69,gem);
    }
   }
   for(int q=-1;q<=1;q+=2){
    b.b(s*4.53,-1.64,q*4.53,1.21,3.35,1.21,metal);
    b.b(s*4.53,-3.54,q*4.53,.89,.53,.89,GOLD);
    b.b(s*4.53,-4.08,q*4.53,.54,.56,.54,0xcd80ff);
   }
  }
 }

 private static void headset(Wearables.Builder b){
  int cyan=0x42ffdc,steel=0x474568,violet=0x9260ff;
  b.b(0,-1.21,.04,7.93,.79,1.95,INK);
  b.b(0,-1.61,.04,6.38,.22,1.8,cyan);
  b.b(0,-.58,.04,7.12,.56,1.69,steel);
  for(int s=-1;s<=1;s+=2){
   b.b(s*4.14,-.58,.04,1.56,1.19,1.94,INK);
   b.b(s*4.86,.87,.04,.89,2.69,1.93,steel);
   b.b(s*4.88,.17,-.97,.64,1.69,.2,cyan);
   b.b(s*4.92,3.36,.1,1.28,4.49,3.94,INK);
   b.b(s*5.56,3.36,.1,.76,4.11,3.55,violet);
   b.b(s*6.02,3.36,.1,.74,3.87,3.17,0x202039);
   for(int q=-1;q<=1;q+=2){
    b.b(s*6.39,3.36+q*1.12,.1,.17,.35,1.71,cyan);
    b.b(s*6.39,3.36,.1+q*1.02,.17,1.93,.35,cyan);
    b.b(s*5.4,3.36,.1+q*1.96,.59,2.69,.23,cyan);
   }
   b.b(s*6.42,3.36,.1,.21,.9,.9,violet);
  }
  b.b(-5.11,4.74,-2.82,.42,.42,2.94,steel);
  b.b(-5.11,5.18,-4.53,.42,1.24,.64,INK);
  b.b(-4.18,5.62,-4.96,2.12,.45,.48,steel);
  b.b(-2.87,5.62,-4.98,1.23,.94,.98,INK);
  b.b(-2.61,5.62,-5.48,.46,.54,.17,cyan);
 }

 private static void shrine(Wearables.Builder b){
  int red=0xe44436,jade=0x56e1bc,roof=0x293049;
  b.b(0,-.23,.47,8.7,.67,3.06,roof);
  b.b(0,-.69,.47,8.03,.37,2.62,0xc92e33);
  b.b(0,-4.22,.73,9.95,.58,.82,red);
  b.b(0,-5.48,.73,10.98,.49,1.32,0xad263a);
  b.b(0,-6,.73,11.43,.58,1.85,roof);
  b.b(0,-4.9,.16,1.32,1.62,.45,GOLD);
  b.b(0,-4.9,-.08,.88,1.16,.22,roof);
  b.b(0,-4.9,-.24,.32,.61,.16,jade);
  for(int s=-1;s<=1;s+=2){
   b.b(s*3.42,-3.05,.73,.96,4.57,1.03,red);
   b.b(s*3.42,-1.18,.73,1.13,.71,1.23,INK);
   b.b(s*3.42,-1.61,.73,1.08,.23,1.16,GOLD);
   b.b(s*5.66,-6.29,.73,1.73,.61,1.83,roof);
   b.b(s*6.45,-6.64,.73,.74,.45,1.79,GOLD);
   b.b(s*5.34,-4.77,.73,.22,1.66,.25,GOLD);
   b.b(s*5.34,-3.77,.73,1.0,1.04,1.01,jade);
   b.b(s*5.34,-3.16,.73,.55,.33,.57,GOLD);
   b.b(s*5.34,-2.58,.73,.37,.93,.35,0xfe8093);
   b.flower(s*3.31,-.97,-.94,.63);
  }
  // White koi with a red cap, saddle markings and a forked tail.
  b.b(-.29,-2.16,-.51,3.13,1.39,1.25,CREAM);
  b.b(-1.43,-2.48,-.51,1.31,1.38,1.36,CREAM);
  b.b(-1.54,-3.08,-.51,1.06,.53,1.39,0xff5634);
  b.b(-.02,-2.21,-.51,.65,1.46,1.37,0xff6236);
  b.b(1.41,-1.99,-.51,.79,.77,.83,CREAM);
  for(int s=-1;s<=1;s+=2){
   b.b(-1.64,-2.45,-.51+s*.68,.33,.33,.16,INK);
   b.b(.33,-1.81,-.51+s*.87,.92,.41,.74,0xffb25a);
   b.b(1.99,-2+s*.37,-.51,.76,.67,.78,0xff743e);
   b.b(2.45,-2+s*.65,-.51,.39,.61,.65,CREAM);
  }
 }
}
