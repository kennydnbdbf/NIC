package nic.kuudra;
import java.util.*;
import java.util.regex.*;

public final class Session {
 static final String START="[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!";
 static final Pattern GHOST=Pattern.compile("^☠\\s+(?:\\[[^\\]]+\\] )?(\\w{1,16}) (.+) and became a ghost\\.$");
 static final Pattern FINAL=Pattern.compile("^(\\w{1,16}) was FINAL KILLED by Kuudra!$");
 final Set<String> players=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
 static final Pattern SUPPLY=Pattern.compile("^(?:\\[[^\\]]+\\] )?(\\w{1,16}) recovered one of Elle.s supplies! \\([1-6]/6\\)$");
 static final Pattern FORMAT=Pattern.compile("§.");
 final Map<String,Integer> deaths=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
 final Map<String,Long> last=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
 int starts,losses,restarts;
 boolean active,pending;
 long started;
 public void leave(){if(active){active=false;pending=true;}last.clear();}
 public void reset(){starts=losses=restarts=0;active=pending=false;deaths.clear();players.clear();last.clear();}
 public String receive(String raw,String self,long now){
  if(raw.indexOf('§')>=0)raw=FORMAT.matcher(raw).replaceAll("");
  if(raw.contains(" > ")||raw.startsWith("From ")||raw.startsWith("To "))return null;
  String line=raw.strip();
  if(active&&now-started>1_800_000L)leave();
  if(line.equals(START)){
   if(active&&now-started<4000)return null;
   leave();if(pending){restarts++;pending=false;}if(self.matches("\\w{1,16}"))players.add(self);active=true;starts++;started=now;return null;
  }
  if(!active)return null;
  if(line.equals("KUUDRA DOWN!")||line.equals("DEFEAT")){
   active=false;
   if(line.equals("DEFEAT"))losses++;
   return null;
  }
  if(line.startsWith("Sending you to ")||line.startsWith("You entered The Catacombs")||line.equals("[NPC] Elle: Talk with me to begin!")){leave();return null;}
  if(line.contains(" recovered one of ")){var member=SUPPLY.matcher(line);if(member.matches())players.add(member.group(1));return null;}
  if(!line.startsWith("☠")&&!line.endsWith("FINAL KILLED by Kuudra!"))return null;
  Matcher g=GHOST.matcher(line),f=FINAL.matcher(line);
  String name;
  if(g.matches()){
   if(g.group(2).startsWith("disconnected"))return null;
   name=g.group(1).equals("You")?self:g.group(1);
  }else if(f.matches())name=f.group(1);
  else return null;
  Long previous=last.get(name);
  if(previous!=null&&now-previous<3000)return null;
  last.put(name,now);deaths.merge(name,1,Integer::sum);
  return null;
 }
 public String report(){
  return "Kuudra · "+starts+" runs · "+restarts+" restarted · "+losses+" failed";
 }
}
