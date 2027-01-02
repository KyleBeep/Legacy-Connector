package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.datafixers.util.Pair;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * The recipe manager calls of 20.2 to 20.6 mods. Their recipes are {@link RecipeHolder}s already (unlike 1.20.1's, see {@link RecipeCompat}); they still
 * look a recipe up with a {@link Container}, where 1.21.1 takes a recipe input.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class LaterRecipes202 {
    private LaterRecipes202() {}

    public static Optional getRecipeFor(RecipeManager manager, RecipeType type, Container container, Level level) {
        return manager.getRecipeFor(type, BridgeHelpers.input(manager, type, container), level);
    }

    public static List getRecipesFor(RecipeManager manager, RecipeType type, Container container, Level level) {
        return new java.util.ArrayList<>(manager.getRecipesFor(type, BridgeHelpers.input(manager, type, container), level));
    }

    /** With the recipe that matched last time: the answer names the id beside the holder. */
    public static Optional getRecipeFor(RecipeManager manager, RecipeType type, Container container, Level level, ResourceLocation last) {
        Optional<RecipeHolder> found = manager.getRecipeFor(type, BridgeHelpers.input(manager, type, container), level, last);
        return found.map(holder -> Pair.of(holder.id(), holder));
    }

    public static Optional cachedGetRecipeFor(RecipeManager.CachedCheck check, Container container, Level level) {
        return check.getRecipeFor(BridgeHelpers.input(level.getRecipeManager(), RoundCompat.checkType(check), container), level);
    }

    public static Map<ResourceLocation, RecipeHolder<?>> byType(RecipeManager manager, RecipeType type) {
        return byId(manager.getAllRecipesFor(type));
    }

    static Map<ResourceLocation, RecipeHolder<?>> byId(Iterable<?> holders) {
        Map<ResourceLocation, RecipeHolder<?>> out = new LinkedHashMap<>();
        for (Object o : holders) {
            RecipeHolder<?> holder = (RecipeHolder<?>) o;
            out.put(holder.id(), holder);
        }
        return out;
    }

    /** {@code RecipeManager.recipes} (field read, by type then id): a copy, which writing into does not change the manager. */
    public static Map<RecipeType<?>, Map<ResourceLocation, RecipeHolder<?>>> recipes(RecipeManager manager) {
        Map<RecipeType<?>, Map<ResourceLocation, RecipeHolder<?>>> out = new LinkedHashMap<>();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            out.computeIfAbsent(holder.value().getType(), type -> new LinkedHashMap<>()).put(holder.id(), holder);
        }
        return out;
    }

    /** {@code ObfuscationReflectionHelper.getPrivateValue}: the recipe maps by reflection hold holders too. */
    public static Object getPrivateValue(Class<?> cls, Object instance, String name) {
        if (instance instanceof RecipeManager manager) {
            if (name.equals("recipes") || name.equals("f_44007_")) return recipes(manager);
            if (name.equals("byName") || name.equals("f_199900_")) return manager.byName;
        }
        return ReflectiveFields1201.getPrivateValue(cls, instance, name);
    }

    /** {@code RecipeManager.recipes = map}: the manager takes exactly these holders. */
    public static void setRecipes(RecipeManager manager, Map<?, ?> map) {
        List<RecipeHolder<?>> holders = new java.util.ArrayList<>();
        for (Object byId : map.values()) {
            for (Object holder : ((Map<?, ?>) byId).values()) holders.add((RecipeHolder<?>) holder);
        }
        manager.replaceRecipes(holders);
    }
}
