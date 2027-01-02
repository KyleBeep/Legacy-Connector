package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonArray;
import java.lang.reflect.Method;
import java.util.function.Predicate;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The size of a shaped recipe pattern that the hooks on 1.19.2's {@code ShapedRecipe.patternFromJson} allow (mechanical crafting and the like), found
 * by asking the put-back method with ever larger patterns, and given to 1.21.1's {@code ShapedRecipePattern}.
 */
public final class ShapedPatternLimit1192 {
    private static final Logger LOG = LoggerFactory.getLogger("legacyconnector");
    /** No mod of the old versions went beyond this; it bounds the search where a hook lifts the limit altogether. */
    private static final int MOST = 32;

    private ShapedPatternLimit1192() {}

    public static void apply() {
        try {
            Method read = ShapedRecipe.class.getDeclaredMethod("patternFromJson", JsonArray.class);
            read.setAccessible(true);
            Predicate<JsonArray> accepts = pattern -> {
                try {
                    read.invoke(null, pattern);
                    return true;
                } catch (ReflectiveOperationException | RuntimeException refused) {
                    return false;
                }
            };
            int width = largest(n -> accepts.test(pattern(1, n)));
            int height = largest(n -> accepts.test(pattern(n, 1)));
            if (width > 3 || height > 3) ShapedRecipePattern.setCraftingSize(Math.max(3, width), Math.max(3, height));
        } catch (NoSuchMethodException | LinkageError e) {
            LOG.debug("No legacy pattern limit to read", e);
        }
    }

    /** The largest size from 3 on that is accepted, each smaller one accepted too. */
    static int largest(java.util.function.IntPredicate accepted) {
        int size = 3;
        while (size < MOST && accepted.test(size + 1)) size++;
        return size;
    }

    static JsonArray pattern(int rows, int columns) {
        JsonArray out = new JsonArray();
        for (int i = 0; i < rows; i++) out.add("x".repeat(columns));
        return out;
    }
}
