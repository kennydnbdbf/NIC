package nic.kuudra;
import java.nio.file.Path;
import java.util.*;
import java.io.IOException;
import net.fabricmc.fabric.api.client.command.v2.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.*;
import net.minecraft.world.scores.*;
import net.minecraft.network.chat.Component;
import com.mojang.brigadier.arguments.*;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;
import nic.kuudra.WaypointBook.Point;

public final class Waypoints {
 static final WaypointBook book=new WaypointBook(Path.of("config","nic-kuudra-waypoints.properties"));
 static ClientLevel level;
 static long seen;
 static boolean preview;
 static int ticks;
 static Point pending;
 static boolean deleting;
 public static void manage(net.minecraft.client.gui.screens.Screen parent){
  Minecraft.getInstance().gui.setScreen(new WaypointManager(parent));
 }
 public static boolean enabled(){return book.enabled;}
 public static int size(){return book.points.size();}
 public static void toggle(){
  try{book.change(null,0,!book.enabled);}catch(IOException e){tell("Save failed: "+e.getMessage());}
 }
 static void tell(String text){Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Tracker.note(text));}
 static void reset(){level=null;seen=0;preview=false;pending=null;WaypointDraw.clear();}
 static void message(String raw){
  if(raw.contains(" > "))return;
  var current=Minecraft.getInstance().level;
  if(current!=level){reset();level=current;}
  String s=Session.FORMAT.matcher(raw).replaceAll("").strip();
  if(s.contains("entered Kuudra's Hollow,")||s.equals(Session.START)||s.equals("[NPC] Elle: Talk with me to begin!"))seen=System.nanoTime()+45000000000L;
  if(s.equals(Session.START))seen=System.nanoTime()+1800000000000L;
  if(s.equals("KUUDRA DOWN!")||s.equals("DEFEAT"))seen=Math.min(seen,System.nanoTime()+15000000000L);
  if(s.startsWith("Sending you to "))seen=0;
 }
 static boolean inArena(){return preview||(seen!=0&&System.nanoTime()<seen);}
 static boolean location(String s){
  String t=Session.FORMAT.matcher(s).replaceAll("").toLowerCase(Locale.ROOT).replaceAll("[^a-z]","");
  return t.contains("kuudrashollow")||t.contains("kuudrahollow");
 }
 static void tick(Minecraft m){
  if(m.level!=level){reset();level=m.level;}
  if(m.level==null||m.player==null)return;
  if(pending!=null&&m.gui.screen()==null){
   Point p=pending;pending=null;
   if(book.points.get(p.id())==p)m.gui.setScreen(new WaypointEditor(p,deleting));
  }
  if(++ticks%10!=0||book.points.isEmpty()||!book.enabled)return;
  if(inHollow(m))seen=Math.max(seen,System.nanoTime()+5000000000L);
 }
 public static boolean inHollow(Minecraft m){return inHollow(m,false);}
 static boolean inHollow(Minecraft m,boolean t5){
  boolean hollow=false,infernal=false;
  var board=m.level.getScoreboard();
  var obj=board.getDisplayObjective(DisplaySlot.SIDEBAR);
  if(obj==null)return false;
  for(var entry:board.listPlayerScores(obj)){
   if(entry.isHidden())continue;
   String text=PlayerTeam.formatNameForTeam(board.getPlayersTeam(entry.owner()),entry.ownerName()).getString();
   String display=entry.display()==null?"":entry.display().getString();
   hollow|=location(text)||location(display);
   if(t5)infernal|=Session.FORMAT.matcher(text+" "+display).replaceAll("").contains("(T5)");
   if(hollow&&(!t5||infernal))return true;
  }
  return false;
 }
 static BlockPos target(Minecraft m){
  HitResult hit=m.player.pick(100,1,false);
  return hit instanceof BlockHitResult b&&hit.getType()==HitResult.Type.BLOCK?b.getBlockPos():m.player.blockPosition().below();
 }
 static int add(FabricClientCommandSource src,String name,boolean here){
  var m=Minecraft.getInstance();
  if(m.player==null)return 0;
  BlockPos pos=here?m.player.blockPosition().below():target(m);
  for(Point p:book.points.values())if(pos.getX()==p.x()&&pos.getY()==p.y()&&pos.getZ()==p.z()){
   src.sendFeedback(Tracker.note("Already marked. Use /nkw edit "+p.id()));return 0;
  }
  int id=book.next;
  try{
   var p=new Point(id,name.isBlank()?"Point "+id:name,pos.getX(),pos.getY(),pos.getZ(),0x54e6cf,true,true,true);
   book.change(p,0,true);WaypointDraw.clear();
   src.sendFeedback(Tracker.note("Added #"+id+" "+p.name()+" at "+p.xyz()+(inArena()?"":" (outside Kuudra: /nkw preview)")));return 1;
  }catch(IllegalArgumentException ex){src.sendError(Tracker.note("Use a name up to 32 characters."));}
   catch(IOException ex){src.sendError(Tracker.note("Save failed: "+ex.getMessage()));}
  return 0;
 }
 static int open(FabricClientCommandSource src,int id,boolean delete){
  var m=Minecraft.getInstance();if(m.player==null)return 0;
  Point p=book.points.get(id);
  if(id==0){
   var pos=target(m);double best=36;
   for(Point candidate:book.points.values()){
    if(pos.equals(new BlockPos(candidate.x(),candidate.y(),candidate.z()))){p=candidate;break;}
    double dist=m.player.position().distanceToSqr(candidate.x()+.5,candidate.y()+.5,candidate.z()+.5);
    if(dist<best){best=dist;p=candidate;}
   }
  }
  if(p==null){src.sendFeedback(Tracker.note("No matching marker. Use /nkw list and specify its ID."));return 0;}
  pending=p;deleting=delete;return 1;
 }
 static int list(FabricClientCommandSource src){
  src.sendFeedback(Tracker.note("/nkw add [name]  |  edit <id>  |  delete <id>  |  here  |  preview"));
  if(book.error!=null)src.sendError(Tracker.note(book.error));
  if(book.points.isEmpty())src.sendFeedback(Tracker.note("No Kuudra waypoints yet."));
  for(Point p:book.points.values())src.sendFeedback(Component.literal("#"+p.id()+"  "+p.name()+"   "+p.xyz()).withColor(p.color()));
  return 1;
 }
 public static void register(){
  ClientTickEvents.END_CLIENT_TICK.register(Waypoints::tick);
  ClientPlayConnectionEvents.DISCONNECT.register((h,m)->reset());
  ClientCommandRegistrationCallback.EVENT.register((d,r)->{
   var root=literal("nkw").executes(c->list(c.getSource()));
   root.then(literal("list").executes(c->list(c.getSource())));
   root.then(literal("preview").executes(c->{preview=!preview;c.getSource().sendFeedback(Tracker.note("Outside Kuudra preview "+(preview?"on":"off")+(book.enabled?"":" (enable Waypoints in NIC)")));return 1;}));
   for(String op:new String[]{"add","here"})root.then(literal(op).executes(c->add(c.getSource(),"",op.equals("here")))
    .then(argument("name",StringArgumentType.greedyString()).executes(c->add(c.getSource(),StringArgumentType.getString(c,"name"),op.equals("here")))));
   for(String op:new String[]{"edit","delete"})root.then(literal(op).executes(c->open(c.getSource(),0,op.equals("delete")))
    .then(argument("id",IntegerArgumentType.integer(1)).suggests((c,b)->{for(int id:book.points.keySet())if((""+id).startsWith(b.getRemaining()))b.suggest(id);return b.buildFuture();})
    .executes(c->open(c.getSource(),IntegerArgumentType.getInteger(c,"id"),op.equals("delete")))));
   d.register(root);
  });
 }
}

