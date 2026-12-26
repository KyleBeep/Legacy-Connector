package org.kylebeep.legacyconnector.v1_7_10.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.net.minecraft.world.WorldProviderSurface;
import legacyconnector.v1_7_10.net.minecraftforge.common.DimensionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnAnswers1710;

/** A mod that registers its own world provider under type 0 has the overworld; one that brings a generator makes its terrain. */
class ReplacedOverworldTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @AfterEach
    void theGamesAgain() {
        DimensionManager.unregisterProviderType(0);
        DimensionManager.registerProviderType(0, WorldProviderSurface.class, true);
    }

    private static void swap(Class<?> provider) {
        DimensionManager.unregisterProviderType(0);
        DimensionManager.registerProviderType(0, provider, true);
    }

    @Test
    void theGamesOwnProviderIsNoReplacement() {
        assertNull(ReplacedOverworld.provider());
        assertNull(DimensionManager.mcc$replacedGeneratorProvider(0));
    }

    @Test
    void aProviderWithoutAGeneratorLeavesTheTerrain() {
        swap(OwnAnswers1710.Sky.class);
        assertSame(OwnAnswers1710.Sky.class, ReplacedOverworld.provider());
        assertNull(DimensionManager.mcc$replacedGeneratorProvider(0));
        assertNull(ReplacedOverworld.generator(null, null), "the generator given");
    }

    @Test
    void aProviderWithAGeneratorMakesIt() {
        swap(OwnAnswers1710.Terrain.class);
        assertEquals(OwnAnswers1710.Terrain.class, DimensionManager.mcc$replacedGeneratorProvider(0));
    }
}
