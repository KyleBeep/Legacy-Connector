package org.kylebeep.legacyconnector.fabric.v1_20_1;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;

/**
 * Fabric API 1.20.1's {@code FabricBrewingRecipeRegistry}: a mod adds its brewing recipes while it initialises. 1.21.1 builds the recipes anew for
 * each server, so they are kept and added to every build.
 */
public final class LegacyBrewingRecipeRegistry {
    private static final List<Consumer<PotionBrewing.Builder>> RECIPES = new CopyOnWriteArrayList<>();
    private static boolean listening;

    private LegacyBrewingRecipeRegistry() {}

    public static void registerPotionRecipe(Potion input, Ingredient ingredient, Potion output) {
        add(builder -> {
            for (Item item : items(ingredient))
                builder.addMix(BuiltInRegistries.POTION.wrapAsHolder(input), item, BuiltInRegistries.POTION.wrapAsHolder(output));
        });
    }

    public static void registerItemRecipe(Item input, Ingredient ingredient, Item output) {
        add(builder -> {
            for (Item item : items(ingredient)) builder.addContainerRecipe(input, item, output);
        });
    }

    /** The shape with potion items (the items a brewing stand takes as bottles). */
    public static void registerItemRecipe(net.minecraft.world.item.PotionItem input, Ingredient ingredient, net.minecraft.world.item.PotionItem output) {
        registerItemRecipe((Item) input, ingredient, (Item) output);
    }

    private static List<Item> items(Ingredient ingredient) {
        return java.util.Arrays.stream(ingredient.getItems()).map(ItemStack::getItem).distinct().toList();
    }

    private static synchronized void add(Consumer<PotionBrewing.Builder> recipe) {
        RECIPES.add(recipe);
        if (listening) return;
        listening = true;
        NeoForge.EVENT_BUS.addListener(RegisterBrewingRecipesEvent.class, event -> apply(event.getBuilder()));
    }

    static void apply(PotionBrewing.Builder builder) {
        for (Consumer<PotionBrewing.Builder> recipe : RECIPES) recipe.accept(builder);
    }
}
