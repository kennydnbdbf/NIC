package snowrain.ui;
public final class Rates {
 private static final long SECOND=1_000_000_000L;
 private final long[] ticks=new long[64],times=new long[64];
 private int first,size,latency;
 private long lastPing;
 private double target;
 public void clear(){first=size=latency=0;}
 public void ping(int ms,long now){latency=ms;lastPing=now;}
 public int latency(long now){return latency>0&&now-lastPing<=90*SECOND?latency:-1;}
 public void sample(long tick,long now,double rate){
  if(rate<=0||!Double.isFinite(rate)){size=0;return;}
  if(size>0){
   int prev=(first+size-1)%64;
   long elapsed=now-times[prev],delta=tick-ticks[prev];
   if(delta==0&&elapsed>=0&&elapsed<SECOND/2)return;
   if(rate!=target||delta<=0||elapsed<0||elapsed>8*SECOND||delta>rate*(elapsed/1e9+2))size=0;
  }
  target=rate;
  while(size>0&&(size==64||now-times[first]>11*SECOND)){first=(first+1)%64;size--;}
  int slot=(first+size++)%64;
  ticks[slot]=tick;times[slot]=now;
 }
 public double tps(long now){
  if(size<2)return -1;
  int end=(first+size-1)%64;
  long elapsed=times[end]-times[first];
  if(now-times[end]>8*SECOND||elapsed<3*SECOND)return -1;
  double value=(ticks[end]-ticks[first])*1e9/elapsed;
  if(value>target*1.25)return -1;
  return Math.min(target,value);
 }
}
