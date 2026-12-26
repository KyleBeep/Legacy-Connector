package org.kylebeep.legacyconnector.v1_7_10.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.MapGenVillage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A saved 1.7.10 village knows after loading that it is one, so its unbuilt chunks still get their houses. */
class VillageStartSaved1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theFlagIsReadAndWritten() {
        var saved = new NBTTagCompound();
        saved.setBoolean("Valid", true);
        var start = new MapGenVillage.Start();
        assertFalse(start.isSizeableStructure());
        start.func_143017_b(saved);
        assertTrue(start.isSizeableStructure());
        var again = new NBTTagCompound();
        start.func_143022_a(again);
        assertEquals(true, again.getBoolean("Valid"));
        start.func_143017_b(new NBTTagCompound()); // saved before the flag was written: counted
        assertFalse(start.isSizeableStructure());
    }
}
