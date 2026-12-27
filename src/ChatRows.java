package snowrain.mixin;
import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChatComponent.class)
public interface ChatRows {
 @Accessor("trimmedMessages") List<GuiMessage.Line> nicLines();
 @Accessor("chatScrollbarPos") int nicScroll();
 @Invoker("getLineHeight") int nicLineHeight();
 @Invoker("getScale") double nicScale();
}
