package org.kylebeep.legacyconnector.fabric.v1_20_1;

import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.util.TriConsumer;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ItemStackNbt;

/**
 * owo-lib's {@code io.wispforest.owo.nbt.NbtKey} (up to 0.11): a named, typed value of a compound tag. The 1.21.1 build of owo dropped it for data
 * components; a Fabric mod of an older Minecraft is renamed to this copy of its shape, and its reads and writes on item stacks go to the custom data
 * ({@code OwoNbtCarrier}).
 */
public class LegacyOwoNbtKey<T> {
    protected final String key;
    protected final Type<T> type;

    public LegacyOwoNbtKey(String key, Type<T> type) {
        this.key = key;
        this.type = type;
    }

    public T get(CompoundTag nbt) {
        return type.getter.apply(nbt, key);
    }

    public void put(CompoundTag nbt, T value) {
        type.setter.accept(nbt, key, value);
    }

    public void delete(CompoundTag nbt) {
        nbt.remove(key);
    }

    public boolean isIn(CompoundTag nbt) {
        return nbt.contains(key, type.nbtEquivalent);
    }

    public static final class Type<T> {
        public static final Type<Byte> BYTE = of(Tag.TAG_BYTE, CompoundTag::getByte, CompoundTag::putByte);
        public static final Type<Short> SHORT = of(Tag.TAG_SHORT, CompoundTag::getShort, CompoundTag::putShort);
        public static final Type<Integer> INT = of(Tag.TAG_INT, CompoundTag::getInt, CompoundTag::putInt);
        public static final Type<Long> LONG = of(Tag.TAG_LONG, CompoundTag::getLong, CompoundTag::putLong);
        public static final Type<Float> FLOAT = of(Tag.TAG_FLOAT, CompoundTag::getFloat, CompoundTag::putFloat);
        public static final Type<Double> DOUBLE = of(Tag.TAG_DOUBLE, CompoundTag::getDouble, CompoundTag::putDouble);
        public static final Type<byte[]> BYTE_ARRAY = of(Tag.TAG_BYTE_ARRAY, CompoundTag::getByteArray, CompoundTag::putByteArray);
        public static final Type<String> STRING = of(Tag.TAG_STRING, CompoundTag::getString, CompoundTag::putString);
        public static final Type<CompoundTag> COMPOUND = of(Tag.TAG_COMPOUND, CompoundTag::getCompound, (nbt, key, value) -> nbt.put(key, value));
        public static final Type<int[]> INT_ARRAY = of(Tag.TAG_INT_ARRAY, CompoundTag::getIntArray, CompoundTag::putIntArray);
        public static final Type<long[]> LONG_ARRAY = of(Tag.TAG_LONG_ARRAY, CompoundTag::getLongArray, CompoundTag::putLongArray);
        public static final Type<ItemStack> ITEM_STACK = of(Tag.TAG_COMPOUND, (nbt, key) -> ItemStackNbt.of(nbt.getCompound(key)),
                (nbt, key, stack) -> nbt.put(key, ItemStackNbt.save(stack, new CompoundTag())));
        public static final Type<ResourceLocation> IDENTIFIER = of(Tag.TAG_STRING, (nbt, key) -> ResourceLocation.tryParse(nbt.getString(key)),
                (nbt, key, id) -> nbt.putString(key, id.toString()));
        public static final Type<Boolean> BOOLEAN = of(Tag.TAG_BYTE, CompoundTag::getBoolean, CompoundTag::putBoolean);

        final byte nbtEquivalent;
        final BiFunction<CompoundTag, String, T> getter;
        final TriConsumer<CompoundTag, String, T> setter;

        private Type(byte nbtEquivalent, BiFunction<CompoundTag, String, T> getter, TriConsumer<CompoundTag, String, T> setter) {
            this.nbtEquivalent = nbtEquivalent;
            this.getter = getter;
            this.setter = setter;
        }

        public <R> Type<R> then(Function<T, R> getter, Function<R, T> setter) {
            return new Type<>(nbtEquivalent, (nbt, key) -> getter.apply(this.getter.apply(nbt, key)),
                    (nbt, key, value) -> this.setter.accept(nbt, key, setter.apply(value)));
        }

        public static <T> Type<T> of(byte nbtEquivalent, BiFunction<CompoundTag, String, T> getter, TriConsumer<CompoundTag, String, T> setter) {
            return new Type<>(nbtEquivalent, getter, setter);
        }

        public static <T> Type<T> ofRegistry(Registry<T> registry) {
            return of(Tag.TAG_STRING, (nbt, key) -> registry.get(ResourceLocation.tryParse(nbt.getString(key))),
                    (nbt, key, value) -> nbt.putString(key, String.valueOf(registry.getKey(value))));
        }
    }

    public static final class ListKey<T> extends LegacyOwoNbtKey<ListTag> {
        private final Type<T> elementType;

        public ListKey(String key, Type<T> elementType) {
            super(key, null);
            this.elementType = elementType;
        }

        @Override
        public ListTag get(CompoundTag nbt) {
            return nbt.getList(key, elementType.nbtEquivalent);
        }

        @Override
        public void put(CompoundTag nbt, ListTag value) {
            nbt.put(key, value);
        }

        @Override
        public boolean isIn(CompoundTag nbt) {
            return nbt.contains(key, Tag.TAG_LIST);
        }
    }
}
