package nic.kuudra;
import java.util.*;
import java.util.regex.Pattern;
public final class Party {
 private static final Pattern REQUEST=Pattern.compile("^Party > (?:\\[[^\\]\\r\\n:]{1,24}\\] )?[a-zA-Z0-9_]{1,16}:\\h*!deathcount\\h*$",Pattern.CASE_INSENSITIVE);
 private static final Pattern HOST=Pattern.compile("^(?:[a-z0-9-]+\\.)*hypixel\\.net\\.?(?::[0-9]{1,5})?$",Pattern.CASE_INSENSITIVE);
 private long next;
 public String answer(String host,String raw,long now,Session s){
  if(now<next||raw.length()>512||host==null||!HOST.matcher(host).matches())return null;
  String clean=Session.FORMAT.matcher(raw).replaceAll("").strip();
  if(!REQUEST.matcher(clean).matches())return null;
  next=now+10000;
  if(s.starts==0)return "pc NIC | No Kuudra runs this session.";
  var entries=new ArrayList<>(s.deaths.entrySet());
  for(String name:s.players)if(!s.deaths.containsKey(name))entries.add(Map.entry(name,0));
  entries.sort(Map.Entry.<String,Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey,String.CASE_INSENSITIVE_ORDER));
  StringBuilder cmd=new StringBuilder("pc NIC | Kuudra deaths ("+s.starts+(s.starts==1?" run) | ":" runs) | "));
  int count=0;
  for(var entry:entries){
   String part=(count==0?"":", ")+entry.getKey()+" "+entry.getValue();
   if(cmd.length()+part.length()>230){cmd.append(" +").append(entries.size()-count).append(" more");break;}
   cmd.append(part);count++;
  }
  if(count==0)cmd.append("No deaths");
  return cmd.toString();
 }
}

