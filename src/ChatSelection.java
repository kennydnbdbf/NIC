package snowrain.ui;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.util.FormattedCharSequence;

public final class ChatSelection {
 private ChatSelection(){}
 public static String at(List<GuiMessage.Line> lines,int scroll,int page,int height,float scale,int spacing,
                         double x,double y,ToIntFunction<FormattedCharSequence> width){
  if(scale<=0||spacing<=0)return null;
  // Match ChatComponent's focused pose and its bottom-up, already filtered line list.
  double left=x/scale-4;
  double fromBottom=Math.floor((height-40)/scale)-y/scale;
  if(left<0||fromBottom<=0)return null;
  int row=(int)Math.ceil(fromBottom/spacing)-1;
  if(row<0||row>=page||scroll+row>=lines.size())return null;
  var line=lines.get(scroll+row);
  if(left>=width.applyAsInt(line.content()))return null;
  String text=ChatFormatting.stripFormatting(line.parent().content().getString());
  return text==null||text.isBlank()?null:text;
 }
}
