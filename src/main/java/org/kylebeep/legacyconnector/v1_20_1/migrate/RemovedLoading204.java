package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.EitherCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Codec helpers of {@code ExtraCodecs} and of NeoForge's {@code CraftingHelper} that 20.2 to 20.4 mods use while they load. */
public final class RemovedLoading204 {
    private RemovedLoading204() {}

    public static <T> Codec<T> adaptJsonSerializer(Function<JsonElement, T> fromJson, Function<T, JsonElement> toJson) {
        return ExtraCodecs.JSON.flatXmap(json -> guard(json, fromJson), value -> guard(value, toJson));
    }

    private static <A, B> DataResult<B> guard(A input, Function<A, B> function) {
        try {
            return DataResult.success(function.apply(input));
        } catch (RuntimeException e) { // a serializer reports bad input by throwing
            return DataResult.error(() -> String.valueOf(e.getMessage()));
        }
    }

    public static <F, S> EitherCodec<F, S> either(Codec<F> first, Codec<S> second) {
        return new EitherCodec<>(first, second);
    }

    public static <T> Codec<T> recursive(Function<Codec<T>, Codec<T>> wrapped) {
        return Codec.recursive("legacy_recursive", wrapped);
    }

    public static Codec<String> sizeLimitedString(int min, int max) {
        return Codec.string(min, max);
    }

    /** A JSON document written as a string. */
    public static Codec<JsonElement> flatJson() {
        return Codec.STRING.flatXmap(text -> guard(text, JsonParser::parseString), json -> DataResult.success(json.toString()));
    }

    /** A cooking result: an item id, {@code {"item": id, "count": n}} as before 1.20.5, or 1.21.1's stack. */
    public static Codec<ItemStack> smeltingResultCodec() {
        Codec<ItemStack> old = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(ItemStack::getItem),
                Codec.INT.optionalFieldOf("count", 1).forGetter(ItemStack::getCount)).apply(i, ItemStack::new));
        Codec<Either<Item, ItemStack>> either = Codec.either(BuiltInRegistries.ITEM.byNameCodec(), Codec.withAlternative(ItemStack.CODEC, old));
        return either.xmap(value -> value.map(ItemStack::new, Function.identity()), stack -> Either.right(stack));
    }

    /** NeoForge's reader of both ingredient formats; 1.21.1's own codecs do that, so the mod's vanilla codec is not needed. */
    public static Codec<Ingredient> makeIngredientCodec(boolean allowEmpty, Codec<Ingredient> vanilla) {
        return allowEmpty ? Ingredient.CODEC : Ingredient.CODEC_NONEMPTY;
    }

    public static CompoundTag getTagForWriting(ItemStack stack) {
        return ItemStackNbt.getTag(stack);
    }
}
