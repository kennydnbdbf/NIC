package snowrain.ui;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import nic.kuudra.Party;

final class OutfitSync {
 private static final Pattern SHARE=Pattern.compile("^Party > (?:\\[[^\\]\\r\\n:]{1,24}\\] )?([A-Za-z0-9_]{1,16})(?: \\[[^\\]\\r\\n:]{1,16}\\])?: NIC outfit ([0-9A-Za-z]{3})$");
 private static final int[] NONE={-1,-1,-1};
 private static final LinkedHashMap<String,int[]> party=new LinkedHashMap<>();


 static void register(){
  ClientReceiveMessageEvents.GAME.register(OutfitSync::receive);
  ClientReceiveMessageEvents.GAME_CANCELED.register(OutfitSync::receive);
  ClientPlayConnectionEvents.DISCONNECT.register((handler,m)->clear());
 }
 static void clear(){party.clear();Cosmetics.shareRequested=false;}
 static boolean available(){
  var server=Minecraft.getInstance().getCurrentServer();
  return server!=null&&Party.HOST.matcher(server.ip).matches();
 }
 static String draft(int[] outfit){
  StringBuilder code=new StringBuilder("/pc NIC outfit ");
  for(int id:outfit)code.append(Character.toUpperCase(Character.forDigit(Cosmetics.code(id==81?-1:id),36)));
  return code.toString();
 }
 static void compose(Minecraft m){
  if(!available()){Cosmetics.notice("Outfit sharing uses Hypixel party chat.");return;}
  // Leave the draft visible for confirmation. Never send a chat message automatically.
  m.gui.setScreen(new ChatScreen(draft(Cosmetics.outfit()),false));
 }
 private static void receive(Component msg,boolean overlay){
  if(overlay||!available())return;
  String raw=msg.getString();
  if(raw.length()<=256&&raw.contains("Party"))accept(raw);
 }
 static void accept(String raw){
  if(raw.length()>256)return;
  String clean=raw.replaceAll("\u00a7.|\\p{Cf}","").strip();
  var match=SHARE.matcher(clean);
  if(!match.matches())return;
  String name=match.group(1).toLowerCase(Locale.ROOT);
  String code=match.group(2);
  if(code.equals("000")){party.remove(name);return;}
  int[] outfit=new int[3];
  for(int slot=0;slot<3;slot++){
   int digit=Character.digit(code.charAt(slot),36);
   if(digit>Cosmetics.GROUPS[slot].length)return;
   outfit[slot]=digit==0?-1:Cosmetics.GROUPS[slot][digit-1];
  }
  if(outfit[1]==81)return;
  party.remove(name);
  if(party.size()>=128)party.pollFirstEntry();
  party.put(name,outfit);
 }
 static int[] lookup(String player){
  return party.getOrDefault(player.toLowerCase(Locale.ROOT),NONE);
 }
 static int[] outfit(int entityId){
  Minecraft m=Minecraft.getInstance();
  if(m.player==null||m.level==null)return NONE;
  if(entityId==m.player.getId())return Cosmetics.outfit();
  if(party.isEmpty()||!(m.level.getEntity(entityId) instanceof AbstractClientPlayer player))return NONE;
  return lookup(player.getGameProfile().name());
 }
}
