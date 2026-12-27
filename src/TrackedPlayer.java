package snowrain.ui;

import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/** What the client currently knows about one player. Null fields mean "unknown" and render as a dash. */
public class TrackedPlayer {
	public final UUID uuid;
	public String name;
	public ClassDef playerClass;
	public Integer level;
	public Integer health;
	public Float distance;
	/** Equipment in the configured slot order; empty stacks for unknown or empty slots. */
	public ItemStack[] gear = new ItemStack[0];
	public GearTier[] gearTiers = new GearTier[0];
	public boolean cachedGear;
	public boolean self;
	public boolean teammate;
	public boolean eliminated;

	public TrackedPlayer(UUID uuid, String name) {
		this.uuid = uuid;
		this.name = name;
	}
}
