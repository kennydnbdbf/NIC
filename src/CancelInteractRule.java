package snowrain.ui;
import static net.minecraft.world.level.block.Blocks.*;
public final class CancelInteractRule {
 public static boolean matches(String raw,net.minecraft.world.level.block.Block b){
  if(b==COBBLESTONE_WALL||b==OAK_FENCE||b==DARK_OAK_FENCE||b==ACACIA_FENCE||
     b==BIRCH_FENCE||b==JUNGLE_FENCE||b==NETHER_BRICK_FENCE||b==SPRUCE_FENCE||
     b==ACACIA_FENCE_GATE||b==DARK_OAK_FENCE_GATE||b==OAK_FENCE_GATE||
     b==JUNGLE_FENCE_GATE||b==SPRUCE_FENCE_GATE||b==HOPPER)return false;
  String name=raw.toLowerCase(java.util.Locale.ROOT);
  return name.contains("ender")||name.contains("rancher");
 }
}
