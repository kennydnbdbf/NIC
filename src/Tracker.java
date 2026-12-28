package nic.kuudra;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.*;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;
public final class Tracker  {
 static final Session session=new Session();
 public static boolean party=true;
 private static final Party replies=new Party();
 public static void reset(){session.reset();}
 public static int runs(){return session.starts;}
 public static int restarts(){return session.restarts;}
 public static int failures(){return session.losses;}
 static Component note(String s){return Component.literal("NIC  ").withColor(0xffc965).append(Component.literal(s).withColor(0xe5f5ff));}
 static void incoming(Component msg,boolean overlay){
  if(overlay)return;
  var m=Minecraft.getInstance();
  String raw=msg.getString();
  Waypoints.message(raw);
  long now=System.nanoTime()/1000000;
  Poisons.message(m,raw,now);
  if(party&&raw.contains("Party")&&m.getConnection()!=null&&m.getCurrentServer()!=null){
   String cmd=replies.answer(m.getCurrentServer().ip,raw,now,session);
   if(cmd!=null)m.getConnection().sendCommand(cmd);
  }
  session.receive(raw,m.getUser().getName(),now);
 }
 public static void register(){
  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(Pearls::tick);
  ClientReceiveMessageEvents.GAME.register(Tracker::incoming);
  ClientReceiveMessageEvents.GAME_CANCELED.register(Tracker::incoming);
  ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->session.leave());
  ClientCommandRegistrationCallback.EVENT.register((d,r)->d.register(literal("kdeaths")
   .executes(c->{c.getSource().sendFeedback(note(session.report()));return 1;})
   .then(literal("reset").executes(c->{session.reset();c.getSource().sendFeedback(note("Session reset."));return 1;}))));
 }
}
