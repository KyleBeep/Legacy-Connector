package org.kylebeep.legacyconnector.v1_10_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Stacks of size 0 a 1.10 mod keeps as templates: the drawer that is being filled holds one, sets its size to 0 and compares with it. */
class KeptStacks1102Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static ItemStack stick(int size) {
        return new ItemStack(Item.getByNameOrId("minecraft:stick"), size, 0);
    }

    @Test
    void aDrawerIsFilledThroughItsTemplate() {
        ItemStack held = stick(5);
        ItemStack template = Redirects1102.outOwn(held.copy());
        Redirects1102.setStackSize(template, 0);
        template = Redirects1102.outOwn(template);
        assertSame(held.getItem(), Redirects1102.outItem(template.getItem()));
        assertTrue(Redirects1102.isItemEqual(template, held));
        assertTrue(Redirects1102.isItemEqual(held, template));
        assertTrue(Redirects1102.areItemsEqual(held, template));
        assertFalse(Redirects1102.areItemsEqual(null, template));
        assertFalse(Redirects1102.areItemStacksEqual(held, template));
        assertTrue(Redirects1102.areItemStacksEqual(stick(0), template));
        Redirects1102.setStackSize(template, Redirects1102.getStackSize(template) + 5);
        assertEquals(5, template.getCount());
        assertTrue(Redirects1102.areItemStacksEqual(held, template));
    }

    /** 1.12.2 copies the fields as they are, whatever the size. */
    @Test
    void aUsedUpStackIsCopiedWithItsItem() {
        ItemStack used = stick(1);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("a", 1);
        used.setTagCompound(tag);
        used.shrink(1);
        ItemStack copy = used.copy();
        assertNotSame(ItemStack.EMPTY, copy);
        assertTrue(copy.isEmpty());
        copy.setCount(2);
        assertEquals(2, copy.getCount());
        assertSame(used.getItem(), copy.getItem());
        assertEquals(1, copy.getTagCompound().getInteger("a"));
        assertSame(ItemStack.EMPTY, ItemStack.EMPTY.copy());
    }

    @Test
    void aSizeBelowZeroIsRemembered() {
        ItemStack stack = stick(2);
        Redirects1102.setStackSize(stack, Redirects1102.getStackSize(stack) - 3);
        assertEquals(-1, Redirects1102.getStackSize(stack));
        Redirects1102.setStackSize(stack, Redirects1102.getStackSize(stack) + 3);
        assertEquals(2, stack.getCount());
    }

    @Test
    void noItemIsNull() {
        assertNull(Redirects1102.outItem(new ItemStack((Item) null).getItem()));
        assertNull(Redirects1102.outItem(Item.getItemById(0)));
        assertNull(Redirects1102.outOwn(ItemStack.EMPTY));
        assertFalse(Redirects1102.isItemEqual(stick(1), null));
        assertTrue(Redirects1102.areItemsEqual(null, null));
    }
}
