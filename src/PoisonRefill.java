package nic.kuudra;

final class PoisonRefill {
 private long next;
 boolean ready(String raw,long now){
  if(now<next)return false;
  String s=Session.FORMAT.matcher(raw).replaceAll("").strip();
  return s.startsWith("[NPC] Elle: ")&&s.contains("The Ballista is finally ready");
 }
 String request(long now,boolean twilight,int target,int held){
  if(now<next||held<0||target<1||target>64)return null;
  next=now+60000;
  if(held>=target)return null;
  return "gfs "+(twilight?"TWILIGHT":"TOXIC")+"_ARROW_POISON "+(target-held);
 }
}
