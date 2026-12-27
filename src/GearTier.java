package snowrain.ui;

/** Item rarity tiers that get a colored slot background. */
public enum GearTier {
	COMMON(0xB0909090),
	UNCOMMON(0xB0399A2E),
	RARE(0xB02F5DB0),
	EPIC(0xB0803AB8),
	LEGENDARY(0xB0C08A1E),
	MYTHIC(0xB0C04AB0);

	public final int slotColor;

	GearTier(int slotColor) {
		this.slotColor = slotColor;
	}
}
