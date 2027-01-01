package snowrain.ui;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;

public final class DeveloperBadge {
 public static final UUID DEV=UUID.fromString("e74490ab-3bd0-4e3b-8486-233f1bf18ae5");
 static final UUID CHILIJUNK=UUID.fromString("52e5b34f-822e-4254-9a92-5c1f7b59f29d");
 public static final java.util.List<UUID> IDS=java.util.List.of(DEV,
  UUID.fromString("6c962687-e505-4ade-8825-2cf84de4a0b3"),
  UUID.fromString("fffb8c8c-7e0d-47d0-a55e-9d021332525c"),
  UUID.fromString("7ab7e0da-2395-4836-9b92-2857f755f412"),CHILIJUNK);
 private static final Pattern SENDER=Pattern.compile("^(?:(?:Party|Guild|Officer|Co-op|All|Team) > |From )?<?(?:\\[[^\\]\\r\\n:<>]{1,24}\\] ){0,5}([A-Za-z0-9_]{1,16})(?: \\[[^\\]\\r\\n:<>]{1,16}\\])?(?:>|:)(?: |$)");
 // SkyBlock can render the player list with synthetic profiles.
 private static final Pattern FORMAT=Pattern.compile("§.|\\p{Cf}");
 private static final Pattern USER=Pattern.compile("[a-zA-Z0-9_]+");
 public static Component tabRow(Component row,String verifiedName){
  return tabRow(DEV,row,verifiedName);
 }
 private static Component tabRow(UUID id,Component row,String verifiedName){
  String line=FORMAT.matcher(row.getString()).replaceAll("");
  if(line.contains("[DEV]"))return row;
  var tokens=USER.matcher(line);
  while(tokens.find()){
   if(!verifiedName.equalsIgnoreCase(tokens.group()))continue;
   String prefix=line.substring(0,tokens.start());
   if(prefix.contains(":")||prefix.contains(">")||line.startsWith(":",tokens.end()))return row;
   return decorate(id,row);
  }
  return row;
 }
 public static Component tab(net.minecraft.client.multiplayer.PlayerInfo info,Component row){
  if(info!=null&&IDS.contains(info.getProfile().id()))return decorate(info.getProfile().id(),row);
  if(row==null)return null;
  var client=net.minecraft.client.Minecraft.getInstance();

  var connection=client.getConnection();
  for(UUID id:IDS){
   var p=connection==null?null:connection.getPlayerInfo(id);
   String name=id.equals(client.getUser().getProfileId())?client.getUser().getName():p==null?null:p.getProfile().name();
   if(name!=null){
    var tagged=tabRow(id,row,name);
    if(tagged!=row)return tagged;
   }
  }
  return row;
 }
 private static long frame=-1;
 private static Component badge;
 public static boolean sender(String line,String name){
  var match=SENDER.matcher(line.replaceAll("Ã‚Â§.","").stripLeading());
  return match.find()&&name.equalsIgnoreCase(match.group(1));
 }
 public static Component decorate(UUID id,Component original){
  if(original==null||id==null||!IDS.contains(id))return original;
  if(!DEV.equals(id)){
   boolean dune=id.equals(IDS.get(3));
   String value=CHILIJUNK.equals(id)?"[BABY]":dune?"[C.O.O.N.]":"[Jagle OG]";
   if(original.getString().contains(value))return original;
   var label=Component.literal(value).withColor(dune?0xffcc66:0x55eaff);
   if(dune)label.withStyle(s->s.withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(Component.literal("Could Often Not"))));
   return Component.empty().append(label).append(" ").append(original);
  }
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
