package snowrain.ui;

import java.net.URI;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

final class UpdateNotice {
 private static final URI RELEASES=URI.create("https://github.com/snowrain27/NIC/releases/latest");
 private static final String TITLE="NIC  •  Update available";
 private boolean pending,shown,checked;
 volatile boolean newer;
 private static final java.util.regex.Pattern VERSION=java.util.regex.Pattern.compile(
  "v?(\\d+)\\.(\\d+)\\.(\\d+)(?:-build\\.\\d+\\.\\d+)?(?:\\+mc[0-9.]+)?");
 static boolean isNewer(String installed,String tag){
  var a=VERSION.matcher(installed);
  var b=VERSION.matcher(tag);
  if(!a.matches()||!b.matches())return false;
  for(int i=1;i<=3;i++){
   int cmp=new java.math.BigInteger(b.group(i)).compareTo(new java.math.BigInteger(a.group(i)));
   if(cmp!=0)return cmp>0;
  }
  return false;
 }
 static boolean available(){
  try{
   String local=net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("snowrainplus")
    .orElseThrow().getMetadata().getVersion().getFriendlyString();
   var conn=URI.create("https://api.github.com/repos/snowrain27/NIC/releases/latest").toURL().openConnection();
   conn.setConnectTimeout(5000);conn.setReadTimeout(5000);
   conn.setRequestProperty("User-Agent","NECRONISCOOL-update");
   try(var in=new java.io.InputStreamReader(conn.getInputStream(),java.nio.charset.StandardCharsets.UTF_8)){
    return isNewer(local,com.google.gson.JsonParser.parseReader(in).getAsJsonObject().get("tag_name").getAsString());
   }
  }catch(Exception ignored){return false;}
 }
 private long started;

 void register(){
  ClientPlayConnectionEvents.JOIN.register((handler,sender,client)->{
   join();
   if(!checked){
    checked=true;
    Thread.startVirtualThread(()->newer=available());
   }
  });
  ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->disconnect());
  ClientTickEvents.END_CLIENT_TICK.register(m->{
   if(!pending||m.player==null||m.level==null||m.gui.screen()!=null||m.gui.overlay()!=null)return;
   if(begin(System.nanoTime())){
    m.gui.hud.getChat().addClientSystemMessage(message());
    m.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(),.35f,1f);
   }
  });
 }
 void join(){pending=!shown;}
 void disconnect(){pending=false;started=0;}
 boolean begin(long now){
  if(!pending||shown||!newer)return false;
  pending=false;shown=true;started=now;return true;
 }
 boolean visible(long now){return started!=0&&now-started<3_000_000_000L;}
 static Component message(){
  return Component.literal("NIC  •  Update available. ").withColor(0xffeeeeee)
   .append(Component.literal("Click here to open GitHub").withStyle(s->s.withColor(0x55ffff)
    .withUnderlined(true).withClickEvent(new ClickEvent.OpenUrl(RELEASES))));
 }
 void draw(Minecraft m,GuiGraphicsExtractor g){
  if(!visible(System.nanoTime()))return;
  float scale=Math.min(g.guiWidth()*.9f/Math.max(1,m.font.width(TITLE)),g.guiHeight()*.25f/m.font.lineHeight);
  var pose=g.pose();pose.pushMatrix();
  try{
   pose.translate(g.guiWidth()/2f,g.guiHeight()/2f);
   pose.scale(scale);
   g.centeredText(m.font,TITLE,0,-m.font.lineHeight/2,Styles.current().text());
  }finally{pose.popMatrix();}
 }
}
