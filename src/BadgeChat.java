package snowrain.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.*;
import net.minecraft.network.chat.FormattedText;
import snowrain.ui.DeveloperBadge;
@Mixin(GuiMessage.class)
abstract class BadgeChat {
 @ModifyArg(method="splitLines",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/components/ComponentRenderUtils;wrapComponents(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/client/gui/Font;)Ljava/util/List;"),index=0)
 private FormattedText nicDeveloper(FormattedText text){
  GuiMessage msg=(GuiMessage)(Object)this;
  var connection=Minecraft.getInstance().getConnection();
  if(connection==null||msg.source()==GuiMessageSource.SYSTEM_CLIENT)return text;
  for(var id:DeveloperBadge.IDS){
   var info=connection.getPlayerInfo(id);
   if(info!=null&&DeveloperBadge.sender(text.getString(),info.getProfile().name()))return DeveloperBadge.decorate(id,msg.content());
  }
  return text;
 }
}
