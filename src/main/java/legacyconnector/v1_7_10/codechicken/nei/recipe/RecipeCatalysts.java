package legacyconnector.v1_7_10.codechicken.nei.recipe;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;

/** GTNH NEI: the machines that run a handler's recipes, kept by the layer for the recipe viewer. */
public class RecipeCatalysts {
    public static void addRecipeCatalyst(List<ItemStack> stacks, Class<? extends IRecipeHandler> handler) {
        for (ItemStack stack : stacks) NeiBridge.addCatalyst(handler.getName(), stack);
    }

    public static void putRecipeCatalysts(String handlerId, List<ItemStack> stacks) {
        NeiBridge.putCatalysts(handlerId, stacks);
    }

    public static void removeRecipeCatalyst(String handlerId, ItemStack stack) {
        NeiBridge.removeCatalyst(handlerId, stack);
    }

    public static boolean containsCatalyst(IRecipeHandler handler, ItemStack stack) {
        return containsCatalyst(getRecipeID(handler), stack);
    }

    public static boolean containsCatalyst(String handlerId, ItemStack stack) {
        return NeiBridge.isCatalyst(handlerId, stack);
    }

    public static String getRecipeID(IRecipeHandler handler) {
        return NeiBridge.handlerId(handler);
    }

    /** NEI reads its own list of machines here; what the mods registered stays. */
    public static void loadCatalystInfo() {
    }
}
