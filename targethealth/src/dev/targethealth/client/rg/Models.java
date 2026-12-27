// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

/** Ravengard's things in the world are item displays, told apart by their model. */
public final class Models {
    private Models() {
    }

    /** For example "item/gameplay/doors/door", or null for anything that isn't Ravengard's. */
    public static String of(Entity entity) {
        var slot = entity instanceof Display.ItemDisplay display ? display.getSlot(0) : null;
        Identifier model = slot == null ? null : slot.get().get(DataComponents.ITEM_MODEL);
        return model != null && model.getNamespace().equals("hypixel_ravengard") ? model.getPath() : null;
    }
}
