package org.kylebeep.legacyconnector.v1_7_10.dimension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderFlat;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderGenerate;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderHell;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod dimension on one of the old game's generators knows its structures again after a restart. */
class OldGenerators1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static class Hills extends ChunkProviderGenerate {
        Hills(World world) {
            super(world, 1L, true);
        }
    }

    @Test
    void theOldGeneratorsLayTheirStructuresOutAgain() {
        assertTrue(LegacyChunkGenerator.rebuildsStructures(ChunkProviderGenerate.class));
        assertTrue(LegacyChunkGenerator.rebuildsStructures(Hills.class));
        assertTrue(LegacyChunkGenerator.rebuildsStructures(ChunkProviderHell.class));
        assertFalse(LegacyChunkGenerator.rebuildsStructures(ChunkProviderFlat.class), "it has none");
    }
}
