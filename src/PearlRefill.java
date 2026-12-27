package nic.kuudra;

final class PearlRefill {
 private int last=-1;
 private boolean pending;
 private long since,stable,next;
 void pause(){last=-1;}
 String request(long now,int count,boolean timer,int threshold,int seconds){
  if(count>=16){pending=false;pause();return null;}
  if(last<0)since=now;
  if(count!=last){last=count;stable=now;}
  // Reserve the entire outstanding withdrawal until inventory confirms delivery.
  if(pending)return null;
  if(now-stable<300||now<next||count<0)return null;
  if(timer?now-since<seconds*1000L:count>threshold)return null;
  pending=true;
  next=now+2000;
  return "gfs ENDER_PEARL "+(16-count);
 }
}
