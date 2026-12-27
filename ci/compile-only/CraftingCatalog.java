package com.ravenutils.crafting;
import java.util.List;
// Optional integration. Compile signatures only, never included in the output.
public final class CraftingCatalog {
    public static native List<CraftingRecipe> all();
    public static native boolean isStale();
}
