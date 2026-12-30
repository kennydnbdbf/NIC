package nic.kuudra;

import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.*;

public enum RendArea {
 NONE,INFERNAL,ISLAND;

 static boolean ownIsland(String line){
  String text=Session.FORMAT.matcher(line).replaceAll("").replaceAll("[^a-zA-Z0-9]","");
  return text.equalsIgnoreCase("YourIsland");
 }
 static RendArea resolve(boolean hollow,boolean t5,boolean island,boolean debug,boolean phaseOk){
  if(hollow)return t5&&!island&&phaseOk?INFERNAL:NONE;
  return island&&!t5&&debug?ISLAND:NONE;
 }
 public static RendArea current(Minecraft m,boolean debug,boolean phaseOk){
  var server=m.getCurrentServer();
  if(server==null||!Party.HOST.matcher(server.ip).matches()||m.level==null)return NONE;
  var board=m.level.getScoreboard();
  var obj=board.getDisplayObjective(DisplaySlot.SIDEBAR);
  if(obj==null)return NONE;
  boolean hollow=false,t5=false,island=false;
  for(var e:board.listPlayerScores(obj)){
   if(e.isHidden())continue;
   String text=PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()),e.ownerName()).getString();
   String display=e.display()==null?"":e.display().getString();
   hollow|=Waypoints.location(text)||Waypoints.location(display);
   t5|=Session.FORMAT.matcher(text+" "+display).replaceAll("").contains("(T5)");
   if(debug)island|=ownIsland(text)||ownIsland(display);
  }
  return resolve(hollow,t5,island,debug,phaseOk);
 }
}
