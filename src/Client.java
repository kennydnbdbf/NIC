package snowrain.ui;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import static snowrain.ui.Prefs.*;
public final class Client implements ClientModInitializer {
 public static boolean request,editor;
 public static long start=System.nanoTime();
 public void onInitializeClient(){

  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(m->{
   Cosmetics.loginTick(m);
   if(Cosmetics.shareRequested){
    Cosmetics.shareRequested=false;
    if(m.player!=null)Cosmetics.share.run();
   }
   if(Cosmetics.requested){
    Cosmetics.requested=false;
    if(m.player!=null)Cosmetics.shop.accept(null);
   }
  });
  var updateNotice=new UpdateNotice();updateNotice.register();
  nic.kuudra.Tracker.register();
  nic.kuudra.Waypoints.register();
  ClientCommandRegistrationCallback.EVENT.register((d,r)->d.register(ClientCommands.literal("tetris").executes(c->{Flux.request=true;return 1;})));
  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(Flux::openRequested);
  KuudraHud.register();KuudraStats.register();
  KuudraActions.register();
  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(m->{
   Scout.tick(m);
   HeldClicks.tick(m);
  });
  if(Cosmetics.hasAddon()){
  net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.COMMAND.register(WarpArt::command);
  net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register(WarpArt::message);
  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(WarpArt::tick);
  HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("snowrainplus","warp_fade"),(g,t)->WarpArt.fade(Minecraft.getInstance(),g));
  }
  Loot.register();
  Chests.register();Roster.register();LastHit.register();Combat.register();
  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(Pickup::tick);
  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(Alerts::tick);
  for(String alias:new String[]{"nic","snow"}) ClientCommandRegistrationCallback.EVENT.register((dispatcher,registry)->dispatcher.register(
   ClientCommands.literal(alias).executes(ctx->{request=true;editor=false;return 1;})
   .then(ClientCommands.literal("share").executes(c->{Cosmetics.shareRequested=true;return 1;}))
   .then(ClientCommands.literal("shop").executes(c->{Cosmetics.requested=true;return 1;}))
   .then(ClientCommands.literal("resetchests").executes(c->ChestCounter.reset()))
   .then(ClientCommands.literal("hud").executes(ctx->{request=true;editor=true;return 1;}))));
  HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR,Identifier.fromNamespaceAndPath("snowrainplus","pearl_routes"),(g,t)->{
   if(dev.targethealth.client.Extras.graphics)KuudraHud.drawPearls(Minecraft.getInstance(),g);
  });
  HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,Identifier.fromNamespaceAndPath("snowrainplus","stats"),(g,t)->{
   Minecraft m=Minecraft.getInstance();
   updateNotice.draw(m,g);
   if(!dev.targethealth.client.Extras.graphics)return;

   Roster.draw(m,g);FloorMarkers.draw(m,g,t.getGameTimeDeltaPartialTick(false));
   nic.kuudra.WaypointDraw.draw(m,g);
   KuudraHud.draw(m,g,t);KuudraStats.draw(m,g);
   if(hud&&m.player!=null&&m.gui.screen()==null)Layout.draw(m,g);
  });
 }
}
