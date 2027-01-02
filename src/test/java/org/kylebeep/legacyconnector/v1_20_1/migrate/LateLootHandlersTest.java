package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A loot table handler that runs again changes a table the game has already frozen. */
class LateLootHandlersTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aFrozenTableTakesAPoolAndIsFrozenAgain() {
        LootTable table = LootTable.lootTable().build();
        table.freeze();
        LateLootHandlers.thawed(table, () -> table.addPool(LootPool.lootPool().add(EmptyLootItem.emptyItem()).name("late").build()));
        assertTrue(table.isFrozen());
        assertTrue(table.getPool("late") != null);
    }
}
