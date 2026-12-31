package snowrain.ui;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;

public final class DeveloperBadge {
 public static final UUID DEV=UUID.fromString("e74490ab-3bd0-4e3b-8486-233f1bf18ae5");
 private static final Pattern SENDER=Pattern.compile("^(?:(?:Party|Guild|Officer|Co-op|All|Team) > |From )?<?(?:\\[[^\\]\\r\\n:<>]{1,24}\\] ){0,5}([A-Za-z0-9_]{1,16})(?: \\[[^\\]\\r\\n:<>]{1,16}\\])?(?:>|:)(?: |$)");
 // SkyBlock can render the player list with synthetic profiles.
 private static final Pattern FORMAT=Pattern.compile("§.|\\p{Cf}");
 private static final Pattern USER=Pattern.compile("[a-zA-Z0-9_]+");
 public static Component tabRow(Component row,String verifiedName){
  String line=FORMAT.matcher(row.getString()).replaceAll("");
  if(line.contains("[DEV]"))return row;
  var tokens=USER.matcher(line);
  while(tokens.find()){
   if(!verifiedName.equalsIgnoreCase(tokens.group()))continue;
   String prefix=line.substring(0,tokens.start());
   if(prefix.contains(":")||prefix.contains(">")||line.startsWith(":",tokens.end()))return row;
   return decorate(DEV,row);
  }
  return row;
 }
 public static Component tab(net.minecraft.client.multiplayer.PlayerInfo info,Component row){
  if(info!=null&&DEV.equals(info.getProfile().id()))return decorate(DEV,row);
  if(row==null)return null;
  var client=net.minecraft.client.Minecraft.getInstance();
  if(DEV.equals(client.getUser().getProfileId()))return tabRow(row,client.getUser().getName());
  var connection=client.getConnection();
  var dev=connection==null?null:connection.getPlayerInfo(DEV);
  return dev==null?row:tabRow(row,dev.getProfile().name());
 }
 private static long frame=-1;
 private static Component badge;
 public static boolean sender(String line,String name){
  var match=SENDER.matcher(line.replaceAll("Ã‚Â§.","").stripLeading());
  return match.find()&&name.equalsIgnoreCase(match.group(1));
 }
 public static Component decorate(UUID id,Component original){
  if(original==null||!DEV.equals(id))return original;
  long now=System.nanoTime()/50000000L;
  if(frame!=now||badge==null){
   var tag=Component.empty().append(Component.object(new AtlasSprite(Identifier.withDefaultNamespace("gui"),Identifier.fromNamespaceAndPath("snowrainplus","dev")),Component.empty())).append(" ");
   for(int i=0;i<5;i++){
    double light=.5+.5*Math.cos(now*.12-i*.85);
    int rgb=((155+(int)(83*light))<<16)|((83+(int)(105*light))<<8)|255;
    tag.append(Component.literal("[DEV]".substring(i,i+1)).withColor(rgb));
   }
   badge=tag.append(" ");
   frame=now;
  }
  return Component.empty().append(badge).append(original);
 }
}
