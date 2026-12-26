package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod keeps an item without a world for its renderer; another mod's hook that asks the entity's level must not stop it (#770). */
class DetachedItem1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void itSurvivesAHookThatAsksForTheLevel() {
        Item item = legacyconnector.v1_7_10.net.minecraft.init.Items.diamond;
        var before = EntityItem.mcc$levelless;
        try {
            EntityItem.mcc$levelless = () -> { throw new NullPointerException("the entity's level"); };
            EntityItem shown = new EntityItem(null, 0, 0, 0, new ItemStack(item, 3));
            assertEquals(3, shown.getEntityItem().stackSize);
            shown.setEntityItemStack(new ItemStack(item, 2));
            assertEquals(item, shown.getEntityItem().getItem());
            assertEquals(2, shown.getEntityItem().stackSize);
        } finally {
            EntityItem.mcc$levelless = before;
        }
        assertEquals(4, new EntityItem(null, 0, 0, 0, new ItemStack(item, 4)).getEntityItem().stackSize);
    }
}
