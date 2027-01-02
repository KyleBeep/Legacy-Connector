package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.fabric.v1_20_1.LegacyOwoNbtKey;

class OwoNbtKeyTest {
    @Test
    void typedValuesOfATag() {
        var count = new LegacyOwoNbtKey<>("count", LegacyOwoNbtKey.Type.INT);
        CompoundTag tag = new CompoundTag();
        assertFalse(count.isIn(tag));
        assertEquals(0, count.get(tag));
        count.put(tag, 3);
        assertEquals(3, count.get(tag));
        count.delete(tag);
        assertFalse(count.isIn(tag));
        var list = new LegacyOwoNbtKey.ListKey<>("items", LegacyOwoNbtKey.Type.COMPOUND);
        ListTag items = new ListTag();
        items.add(new CompoundTag());
        list.put(tag, items);
        assertEquals(1, list.get(tag).size());
    }
}
