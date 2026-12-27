package snowrain.mixin;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snowrain.ui.ChatSelection;
import snowrain.ui.Prefs;

@Mixin(ChatScreen.class)
abstract class CopyChat {
 // Let command suggestions and vanilla controls handle their own clicks first.
 @Inject(method="mouseClicked",at=@At("RETURN"),cancellable=true)
 private void nicCopy(MouseButtonEvent event,boolean twice,CallbackInfoReturnable<Boolean> ci){
  if(event.button()!=InputConstants.MOUSE_BUTTON_RIGHT||ci.getReturnValueZ()||!Prefs.copyChat)return;
  var mc=Minecraft.getInstance();
  var chat=mc.gui.hud.getChat();
  var rows=(ChatRows)chat;
  String text=ChatSelection.at(rows.nicLines(),rows.nicScroll(),chat.getLinesPerPage(),
    mc.getWindow().getGuiScaledHeight(),(float)rows.nicScale(),rows.nicLineHeight(),
    event.x(),event.y(),mc.font::width);
  if(text==null)return;
  mc.keyboardHandler.setClipboard(text);
  if(Prefs.copyFeedback)mc.gui.hud.setOverlayMessage(Component.literal("Message copied"),false);
  ci.setReturnValue(true);
 }
}
