package snowrain.ui;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Works out an item's rarity tier from what the item itself carries: lore text, name color, vanilla rarity. */
public final class GearReader {
	private static final Pattern WORD = Pattern.compile("\\b(MYTHIC|LEGENDARY|EPIC|UNCOMMON|RARE|COMMON)\\b");

	private GearReader() {}

	public static GearTier tierOf(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return null;
		try {
			var lore=stack.get(DataComponents.LORE);
            if(lore!=null)for(var line:lore.lines()){
                String raw=line.getString();
                if(raw.indexOf('\ue208')>=0)return GearTier.EPIC;
                if(raw.indexOf('\ue211')>=0)return GearTier.LEGENDARY;
            }
            Tier mapped=Tier.lore(stack);
            if(mapped!=null)return GearTier.valueOf(mapped.name());
            GearTier t = fromLore(stack);
			if (t != null) return t;
			Integer color=Tier.color(stack);
            if(color!=null){
                if(color==0x30ac35)return GearTier.UNCOMMON;
                if(color==0x2e81e3)return GearTier.RARE;
            }
            t = fromCustomNameColor(stack);
			if (t != null) return t;
			return switch (stack.getRarity()) {
				case UNCOMMON -> GearTier.UNCOMMON;
				case RARE -> GearTier.RARE;
				case EPIC -> GearTier.EPIC;
				default -> GearTier.COMMON;
			};
		} catch (RuntimeException e) {
			return GearTier.COMMON;
		}
	}

	private static GearTier fromLore(ItemStack stack) {
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore == null) return null;
		List<Component> lines = lore.lines();
		// Rarity is usually the last lore line, so search from the bottom.
		for (int i = lines.size() - 1; i >= 0; i--) {
			String s = ChatFormatting.stripFormatting(lines.get(i).getString());
			if (s == null) continue;
			var m = WORD.matcher(s.toUpperCase(Locale.ROOT));
			if (m.find()) return GearTier.valueOf(m.group(1));
		}
		return null;
	}

	private static GearTier fromCustomNameColor(ItemStack stack) {
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		if (name == null) return null;
		TextColor color = name.getStyle().getColor();
		if (color == null && !name.getSiblings().isEmpty()) color = name.getSiblings().getFirst().getStyle().getColor();
		if (color == null) return null;
		return switch (color.getValue() & 0xFFFFFF) {
			case 0xFFFFFF, 0xAAAAAA -> GearTier.COMMON;
			case 0x55FF55, 0x00AA00, 0xFFFF55 -> GearTier.UNCOMMON;
			case 0x5555FF, 0x0000AA, 0x55FFFF, 0x00AAAA -> GearTier.RARE;
			case 0xAA00AA -> GearTier.EPIC;
			case 0xFFAA00 -> GearTier.LEGENDARY;
			case 0xFF55FF -> GearTier.MYTHIC;
			default -> null;
		};
	}
}
