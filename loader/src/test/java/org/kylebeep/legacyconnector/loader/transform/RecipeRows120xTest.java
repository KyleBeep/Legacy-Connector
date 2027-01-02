package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Recipes are RecipeHolders since 20.2: only 1.20.1 jars may have them unwrapped. One test per release. */
class RecipeRows120xTest {
    private static final String MANAGER = "net/minecraft/world/item/crafting/RecipeManager";

    private static void holdersKept(ForwardStage stage) {
        String calls = new String(stage.read("mc-calls.tsv"), StandardCharsets.UTF_8);
        for (String line : calls.split("\r?\n")) {
            if (line.startsWith("#")) continue;
            String[] row = line.split("\t");
            if (row.length > 3 && row[0].startsWith(MANAGER) && !row[1].equals("fromJson") && !row[1].equals("getRemainingItemsFor")
                    && !row[1].equals("<init>") && !row[1].equals("$get$context")) {
                assertTrue(row[3].equals("LaterRecipes202"), line);
            }
        }
        for (String gone : List.of("RecipeCompat\tawardRecipes", "RecipeCompat\tupdateRecipes", "RecipeCompat\tupdatedRecipes", "RecipeCompat\tstonecutterRecipes",
                "RecipeCompat\tcampfireRecipe", "RecipeCompat\taddRecipes", "RecipeCollections1201\tgetRecipes", "RecipePlacement1201\tusedRecipes")) {
            assertFalse(calls.contains(gone), gone);
        }
        assertTrue(calls.contains(MANAGER + "\tgetRecipeFor\t"));
        // the maps read by reflection: holders too
        assertTrue(calls.contains("LaterRecipes202\tgetPrivateValue"));
        assertFalse(calls.contains("ReflectiveFields1201\tgetPrivateValue"));
        var bridges = Mc1201Tables.load(stage).bridges.stream().filter(b -> b.oldName().equals("getRecipeFor")).toList();
        assertFalse(bridges.isEmpty());
        assertFalse(bridges.toString().contains("recipeHolderOptional"), bridges.toString());
    }

    @Test
    void release1202() {
        holdersKept(ForwardStage.G_1202);
    }

    @Test
    void release1203() {
        holdersKept(ForwardStage.G_1203);
    }

    @Test
    void release1204() {
        holdersKept(ForwardStage.G_1204);
    }

    @Test
    void release1205() {
        holdersKept(ForwardStage.G_1205);
    }

    @Test
    void release1206() {
        holdersKept(ForwardStage.G_1206);
    }

    @Test
    void forge1201StillUnwraps() {
        String calls = new String(ForwardStage.D_1201.read("mc-calls.tsv"), StandardCharsets.UTF_8);
        assertTrue(calls.contains("RecipeCompat\tgetAllRecipesFor"));
        assertFalse(calls.contains("LaterRecipes202"));
    }
}
