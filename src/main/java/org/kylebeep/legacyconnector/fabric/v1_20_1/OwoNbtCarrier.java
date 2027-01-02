package org.kylebeep.legacyconnector.fabric.v1_20_1;

import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ItemStackNbt;

/** The methods owo-lib up to 0.11 added to item stacks and compound tags ({@code NbtCarrier}); a stack's on its custom data (see {@link LegacyOwoNbtKey}). */
public final class OwoNbtCarrier {
    private OwoNbtCarrier() {}

    private static CompoundTag read(ItemStack stack) {
        CompoundTag tag = ItemStackNbt.getTag(stack);
        return tag == null ? new CompoundTag() : tag;
    }

    public static <T> T get(ItemStack stack, LegacyOwoNbtKey<T> key) {
        return key.get(read(stack));
    }

    public static <T> T getOr(ItemStack stack, LegacyOwoNbtKey<T> key, T other) {
        CompoundTag tag = read(stack);
        return key.isIn(tag) ? key.get(tag) : other;
    }

    public static <T> void put(ItemStack stack, LegacyOwoNbtKey<T> key, T value) {
        key.put(ItemStackNbt.getOrCreateTag(stack), value);
    }

    public static boolean has(ItemStack stack, LegacyOwoNbtKey<?> key) {
        return key.isIn(read(stack));
    }

    public static void delete(ItemStack stack, LegacyOwoNbtKey<?> key) {
        CompoundTag tag = ItemStackNbt.getTag(stack);
        if (tag != null) key.delete(tag);
    }

    public static <T> void mutate(ItemStack stack, LegacyOwoNbtKey<T> key, Function<T, T> change) {
        put(stack, key, change.apply(get(stack, key)));
    }

    public static <T> T get(CompoundTag tag, LegacyOwoNbtKey<T> key) {
        return key.get(tag);
    }

    public static <T> T getOr(CompoundTag tag, LegacyOwoNbtKey<T> key, T other) {
        return key.isIn(tag) ? key.get(tag) : other;
    }

    public static <T> void put(CompoundTag tag, LegacyOwoNbtKey<T> key, T value) {
        key.put(tag, value);
    }

    public static boolean has(CompoundTag tag, LegacyOwoNbtKey<?> key) {
        return key.isIn(tag);
    }

    public static void delete(CompoundTag tag, LegacyOwoNbtKey<?> key) {
        key.delete(tag);
    }

    public static <T> void mutate(CompoundTag tag, LegacyOwoNbtKey<T> key, Function<T, T> change) {
        key.put(tag, change.apply(key.get(tag)));
    }
}
