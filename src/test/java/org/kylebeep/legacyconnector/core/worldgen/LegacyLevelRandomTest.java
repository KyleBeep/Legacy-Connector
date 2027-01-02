package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import org.junit.jupiter.api.Test;

/**
 * A level's random drawn from inside a hosted legacy mod's feature on a generation thread goes to a random of that thread (a java.util.Random up to
 * 1.18.2 was safe there); on the server thread, and outside legacy features, every draw goes to the level's own random, so its owner checks stay.
 */
class LegacyLevelRandomTest {
    /** A level random that, like C2ME's checked one, refuses draws once told it is off its thread. */
    static final class Checked extends SingleThreadedRandomSource {
        boolean offThread;

        Checked() {
            super(1L);
        }

        @Override
        public int next(int bits) {
            if (offThread) throw new java.util.ConcurrentModificationException("drawn off the server thread");
            return super.next(bits);
        }
    }

    @Test
    void insideALegacyFeatureOffTheServerThreadDrawsGoToTheThreadsRandom() {
        Checked own = new Checked();
        own.offThread = true;
        LegacyLevelRandom r = new LegacyLevelRandom(own, () -> false);
        LegacyFeatureGuard.enter();
        try {
            assertNotSame(own, r.current());
            r.nextInt(10);
            r.nextFloat();
            r.nextGaussian();
        } finally {
            LegacyFeatureGuard.exit();
        }
    }

    @Test
    void outsideLegacyFeaturesDrawsStayOnTheLevelsRandom() {
        Checked own = new Checked();
        own.offThread = true;
        LegacyLevelRandom r = new LegacyLevelRandom(own, () -> false);
        assertSame(own, r.current());
        assertThrows(java.util.ConcurrentModificationException.class, () -> r.nextInt(10));
    }

    @Test
    void onTheServerThreadDrawsStayOnTheLevelsRandomEvenInsideALegacyFeature() {
        RandomSource own = RandomSource.create(5L);
        LegacyLevelRandom r = new LegacyLevelRandom(own, () -> true);
        LegacyFeatureGuard.enter();
        try {
            assertSame(own, r.current());
        } finally {
            LegacyFeatureGuard.exit();
        }
        LegacyFeatureGuard.exit(); // an unmatched exit does not go below zero
        org.junit.jupiter.api.Assertions.assertFalse(LegacyFeatureGuard.inLegacyFeature());
    }
    /** The draw of a mob's constructor while a generation thread makes it and the server thread draws: two threads on one vanilla random. */
    @Test
    void twoThreadsOnlyTheLegacyOneGetsItsOwnRandom() throws Exception {
        Checked own = new Checked();
        Thread server = Thread.currentThread();
        LegacyLevelRandom r = new LegacyLevelRandom(own, () -> Thread.currentThread() == server);
        var failure = new java.util.concurrent.atomic.AtomicReference<Throwable>();
        Thread worker = new Thread(() -> {
            own.offThread = true;
            try {
                // the biome is the mod's, the code is all vanilla's
                LegacyFeatureGuard.forData("a_mod", java.util.Set.of("a_mod"), () -> r.nextInt(10));
                assertThrows(java.util.ConcurrentModificationException.class,
                        () -> LegacyFeatureGuard.forData("modern", java.util.Set.of("a_mod"), () -> r.nextInt(10)));
            } catch (Throwable t) {
                failure.set(t);
            } finally {
                own.offThread = false;
            }
        });
        worker.start();
        worker.join();
        r.nextInt(10);
        org.junit.jupiter.api.Assertions.assertNull(failure.get());
        org.junit.jupiter.api.Assertions.assertFalse(LegacyFeatureGuard.inLegacyFeature());
    }

    @Test
    void aModsCodeAnywhereBelowTheDrawCounts() {
        org.junit.jupiter.api.Assertions.assertTrue(LegacyFeatureGuard.onStack(type -> type == LegacyLevelRandomTest.class));
        org.junit.jupiter.api.Assertions.assertFalse(LegacyFeatureGuard.onStack(type -> type == String.class));
    }
    /** A Fabric mod counts as a Forge one does, under its module's name. */
    @Test
    void aFabricIdIsAlsoItsModulesName() {
        var names = LegacyFeatureGuard.moduleNames(java.util.Set.of("a-mod", "the_other"));
        org.junit.jupiter.api.Assertions.assertTrue(names.contains("a_mod") && names.contains("a-mod") && names.contains("the_other"));
    }
}
