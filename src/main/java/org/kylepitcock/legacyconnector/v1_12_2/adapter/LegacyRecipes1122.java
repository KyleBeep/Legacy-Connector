package org.kylepitcock.legacyconnector.v1_12_2.adapter;

import com.google.gson.JsonObject;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.IRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.WorldBridge1122;
/**
 * 1.12.2 crafting recipes that a data pack recipe alone cannot express. A mod's SUBCLASS of the shaped or shapeless recipe classes with
 * its own matching or result (upgrade recipes that keep the input's NBT, upgrade kits that only fit one tier) is generated with the
 * data pack's pattern, so recipe viewers show it normally, while matching and the result come from the legacy object. An ingredient that
 * a mod registered as a stack with NBT matches by item as 1.12 did, but is shown with that NBT.
 */
public final class LegacyRecipes1122 {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Recipes");
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "legacyconnector");
    private static final RegistryObject<RecipeSerializer<Shaped>> SHAPED = SERIALIZERS.register("legacy_shaped_1122", ShapedSerializer::new);
    private static final RegistryObject<RecipeSerializer<Shapeless>> SHAPELESS = SERIALIZERS.register("legacy_shapeless_1122", ShapelessSerializer::new);
    private static final RegistryObject<RecipeSerializer<Custom>> CUSTOM = SERIALIZERS.register("legacy_custom_1122", CustomSerializer::new);

    private static int failures;

    private LegacyRecipes1122() {}

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }

    public static String shapedType() {
        return "legacyconnector:legacy_shaped_1122";
    }

    public static String shapelessType() {
        return "legacyconnector:legacy_shapeless_1122";
    }

    /** A recipe class of the mod's own (neither shaped nor shapeless): matching, result and leftovers are all the legacy object's. */
    public static String customType() {
        return "legacyconnector:legacy_custom_1122";
    }

    /** Whether a mod class between the recipe's class and the layer's own declares matching or result logic. */
    public static boolean overridesLogic(IRecipe recipe) {
        for (Class<?> c = recipe.getClass(); c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
            try {
                for (var m : c.getDeclaredMethods()) {
                    if (m.isBridge() || java.lang.reflect.Modifier.isStatic(m.getModifiers())) continue;
                    if (m.getName().equals("getCraftingResult") && m.getParameterCount() == 1
                            || m.getName().equals("matches") && m.getParameterCount() == 2) return true;
                }
            } catch (LinkageError e) {
                return false;
            }
        }
        return false;
    }

    /** The registry by name: a crafting grid asks every delegating recipe, so a scan of the registry per question is too slow. */
    private static final java.util.Map<String, IRecipe> BY_NAME = new java.util.concurrent.ConcurrentHashMap<>();

    private static IRecipe legacy(ResourceLocation name) {
        String id = name.toString();
        IRecipe known = BY_NAME.get(id);
        if (known != null && Registries1122.RECIPES.containsValue(known)) return known;
        BY_NAME.clear();
        for (var e : Registries1122.RECIPES.getEntries()) {
            if (e.getKey() != null) BY_NAME.put(e.getKey().toString(), e.getValue());
        }
        return BY_NAME.get(id);
    }

    /** The grid as the legacy code expects it: a crafting table's 3x3 (or larger), the trimmed input in its upper left. */
    private static InventoryCrafting grid(CraftingContainer input) {
        InventoryCrafting grid = new InventoryCrafting((Container) null, Math.max(3, input.getWidth()), Math.max(3, input.getHeight()));
        for (int y = 0; y < input.getHeight(); y++) {
            for (int x = 0; x < input.getWidth(); x++) {
                grid.setInventorySlotContents(x + y * grid.getWidth(), Stacks1122.fromModern(input.getItem(x + y * input.getWidth())));
            }
        }
        return grid;
    }

    private static void failed(ResourceLocation name, Throwable e) {
        if (failures++ < 5 || failures % 500 == 0) LOG.warn("The 1.12.2 recipe {} failed ({} so far): {}", name, failures, e.toString());
    }

    private static boolean matches(ResourceLocation name, CraftingContainer input, Level level) {
        IRecipe r = legacy(name);
        if (r == null || input.isEmpty()) return false;
        try {
            InventoryCrafting grid = grid(input);
            if (!r.matches(grid, WorldBridge1122.wrap(level))) return false;
            var out = r.getCraftingResult(grid);
            return out != null && !out.isEmpty();
        } catch (RuntimeException | LinkageError e) {
            failed(name, e);
            return false;
        }
    }

    private static ItemStack assemble(ResourceLocation name, CraftingContainer input) {
        IRecipe r = legacy(name);
        if (r == null) return ItemStack.EMPTY;
        try {
            var out = r.getCraftingResult(grid(input));
            return out == null ? ItemStack.EMPTY : Stacks1122.toModern(out).copy();
        } catch (RuntimeException | LinkageError e) {
            failed(name, e);
            return ItemStack.EMPTY;
        }
    }

    private static final class Shaped extends ShapedRecipe {
        private final ResourceLocation name;

        Shaped(ShapedRecipe from, ResourceLocation name) {
            super(from.getId(), from.getGroup(), from.category(), from.getWidth(), from.getHeight(), from.getIngredients(),
                    from.getResultItem(RegistryAccess.EMPTY));
            this.name = name;
        }

        @Override
        public boolean matches(CraftingContainer input, Level level) {
            return LegacyRecipes1122.matches(name, input, level);
        }

        @Override
        public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            return LegacyRecipes1122.assemble(name, input);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SHAPED.get();
        }
    }

    private static final class Shapeless extends ShapelessRecipe {
        private final ResourceLocation name;

        Shapeless(ShapelessRecipe from, ResourceLocation name) {
            super(from.getId(), from.getGroup(), from.category(), from.getResultItem(RegistryAccess.EMPTY), from.getIngredients());
            this.name = name;
        }

        @Override
        public boolean matches(CraftingContainer input, Level level) {
            return LegacyRecipes1122.matches(name, input, level);
        }

        @Override
        public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            return LegacyRecipes1122.assemble(name, input);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SHAPELESS.get();
        }
    }

    /** Special, so recipe books and viewers leave it to the mod's own JEI wrappers (1.12 JEI did not show unknown recipe classes either). */
    private static final class Custom extends net.minecraft.world.item.crafting.CustomRecipe {
        private final ResourceLocation name;

        Custom(ResourceLocation id, ResourceLocation name) {
            super(id, CraftingBookCategory.MISC);
            this.name = name;
        }

        @Override
        public boolean matches(CraftingContainer input, Level level) {
            return LegacyRecipes1122.matches(name, input, level);
        }

        @Override
        public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            return LegacyRecipes1122.assemble(name, input);
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
            IRecipe r = legacy(name);
            if (r == null) return super.getRemainingItems(input);
            try {
                InventoryCrafting grid = grid(input);
                var left = r.getRemainingItems(grid);
                NonNullList<ItemStack> out = NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
                for (int y = 0; y < input.getHeight(); y++) {
                    for (int x = 0; x < input.getWidth(); x++) {
                        int slot = x + y * grid.getWidth();
                        if (left != null && slot < left.size()) out.set(x + y * input.getWidth(), Stacks1122.toModern(left.get(slot)).copy());
                    }
                }
                return out;
            } catch (RuntimeException | LinkageError e) {
                failed(name, e);
                return super.getRemainingItems(input);
            }
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return true;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return CUSTOM.get();
        }
    }

    private static ResourceLocation legacyName(JsonObject json) {
        return new ResourceLocation(GsonHelper.getAsString(json, "legacy"));
    }

    private static final class CustomSerializer implements RecipeSerializer<Custom> {
        @Override public Custom fromJson(ResourceLocation id, JsonObject json) {
            return new Custom(id, legacyName(json));
        }

        @Override public Custom fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new Custom(id, buf.readResourceLocation());
        }

        @Override public void toNetwork(FriendlyByteBuf buf, Custom recipe) {
            buf.writeResourceLocation(recipe.name);
        }
    }

    /** Vanilla's shaped format plus the legacy recipe name ({@code "legacy"}). */
    private static final class ShapedSerializer implements RecipeSerializer<Shaped> {
        @Override public Shaped fromJson(ResourceLocation id, JsonObject json) {
            return new Shaped(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json), legacyName(json));
        }

        @Override public Shaped fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf);
            return new Shaped(base, buf.readResourceLocation());
        }

        @Override public void toNetwork(FriendlyByteBuf buf, Shaped recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
            buf.writeResourceLocation(recipe.name);
        }
    }

    private static final class ShapelessSerializer implements RecipeSerializer<Shapeless> {
        @Override public Shapeless fromJson(ResourceLocation id, JsonObject json) {
            return new Shapeless(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json), legacyName(json));
        }

        @Override public Shapeless fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            ShapelessRecipe base = RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf);
            return new Shapeless(base, buf.readResourceLocation());
        }

        @Override public void toNetwork(FriendlyByteBuf buf, Shapeless recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
            buf.writeResourceLocation(recipe.name);
        }
    }

    /** Matches by item, as a 1.12 stack ingredient did (NBT ignored), and shows the registered stacks with their NBT: vanilla 1.20.1's own stack ingredient does both. */
    public static final class ShownStacks {
        private ShownStacks() {}

        // shortcut: the NBT shown in viewers is lost when the ingredient goes through JSON (data pack); upgrade to a Forge IIngredientSerializer if that matters
        public static Ingredient of(List<ItemStack> stacks) {
            return Ingredient.of(stacks.stream());
        }
    }
}
