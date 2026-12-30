package snowrain.ui;

// Inclusive upper bounds in milliseconds, in RunBook phase order, then overall/pace.
final class SplitRating {
 static final int TOTAL=7;
 private static final int[][] limits={
  {22000,23000,24600,27000,30000,34000},
  {12000,13500,15000,17000,19000,20000},
  {4000,4400,5000,5500,6000,7000},
  {0,0,0,100,300,800},
  {2500,3200,3600,3800,4200,4500},
  {3500,4000,4600,4800,5000,5200},
  {1700,2000,2300,2800,3300,4000},
  {50000,52490,59490,65000,70000,80000}
 };
 private static final int[] colors={
  0xffffffff,0xffaa00aa,0xff5555ff,0xff55ff55,0xffffaa00,0xffff5555,0xffaa0000
 };
 static int color(int phase,long ms,int accent,boolean rated){
  if(!rated)return accent;
  if(ms<=0)return colors[0];
  // IQ's overall purple band includes exactly 50.00 seconds.
  if(phase==TOTAL&&ms==50000)return colors[1];
  int[] row=limits[phase];
  for(int i=0;i<row.length;i++)if(ms<=row[i])return colors[i];
  return colors[6];
 }
}
