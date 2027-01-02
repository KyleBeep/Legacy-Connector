package org.kylebeep.legacyconnector.mixin;

import com.google.gson.JsonArray;
import com.google.gson.JsonSyntaxException;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.19.2's {@code ShapedRecipe.patternFromJson} with its limits of three rows and columns, put back ({@code E} row of
 * {@code forward/1.20.1/mixin-targets.tsv}) so that mods which raise them by changing its constants have it to change.
 * {@code ShapedPatternLimit1192} asks it what it accepts before the recipes load and gives 1.21.1's pattern the same size.
 */
@Mixin(value = ShapedRecipe.class, priority = 100)
public abstract class ShapedPatternLimitLegacy1192Mixin {
    private static String[] patternFromJson(JsonArray rows) {
        String[] pattern = new String[rows.size()];
        if (pattern.length > 3) throw new JsonSyntaxException("Invalid pattern: too many rows, 3 is maximum");
        if (pattern.length == 0) throw new JsonSyntaxException("Invalid pattern: empty pattern not allowed");
        for (int i = 0; i < pattern.length; i++) {
            String row = GsonHelper.convertToString(rows.get(i), "pattern[" + i + "]");
            if (row.length() > 3) throw new JsonSyntaxException("Invalid pattern: too many columns, 3 is maximum");
            if (i > 0 && pattern[0].length() != row.length()) throw new JsonSyntaxException("Invalid pattern: each row must be the same width");
            pattern[i] = row;
        }
        return pattern;
    }
}
