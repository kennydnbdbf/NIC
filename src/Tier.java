package snowrain.ui;
import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

enum Tier {
 COMMON("Common"),UNCOMMON("Uncommon"),RARE("Rare");
 final String label;
 Tier(String label){this.label=label;}
 Tier next(){return switch(this){case COMMON->UNCOMMON;case UNCOMMON->RARE;case RARE->COMMON;};}
 static Tier setting(String name){
  try{return valueOf(name);}catch(IllegalArgumentException ex){return RARE;}
 }
 boolean accepts(Tier value){return value!=null&&value.ordinal()>=ordinal();}
 static final Pattern LINE=Pattern.compile("^[^\\p{L}\\d]*(?:(?i:rarity)\\s*[:=-]?\\s*)?((?i:uncommon|common|rare))\\b(?:\\s+[A-Z][A-Z _-]*)?[^\\p{L}\\d]*$");
 static Tier lore(ItemStack item){
  var lore=item.get(DataComponents.LORE);
  if(lore!=null)for(var line:lore.lines()){
   String text=Loot.clean(line.getString());
   // hypixel_ravengard/font/ravengard.json, tags/common, uncommon and rare.
   if(text.indexOf('\ue203')>=0)return COMMON;
   if(text.indexOf('\ue21c')>=0)return UNCOMMON;
   if(text.indexOf('\ue218')>=0)return RARE;
   var match=LINE.matcher(text);
   if(match.matches())return valueOf(match.group(1).toUpperCase(Locale.ROOT));
  }
  return null;
 }
 static Integer color(ItemStack item){
  var name=item.getHoverName();
  for(var part:name.toFlatList()){
   var c=part.getStyle().getColor();
   if(c!=null&&part.getString().codePoints().anyMatch(Character::isLetter))return c.getValue();
  }
  var c=name.getStyle().getColor();
  return c==null?null:c.getValue();
 }
 static Tier of(ItemStack stack){
  if(stack.isEmpty()||Loot.menuItem(stack))return null;
  Tier tier=lore(stack);
  if(tier!=null)return tier;
  Integer rgb=color(stack);
  if(rgb==null)return null;
  return switch(rgb&0xffffff){
   case 0xffffff->COMMON;
   case 0x30ac35->UNCOMMON;
   case 0x2e81e3->RARE;
   default->null;
  };
 }
}
