package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.server.level.ChunkResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** A generator that waits for the chunk it is generating fails after a while; the world does not hang (#770). */
class GenerationWaitsTest {
    private final long limit = GenerationWaits.limitNanos, later = GenerationWaits.laterNanos;

    @AfterEach
    void restore() {
        GenerationWaits.limitNanos = limit;
        GenerationWaits.laterNanos = later;
        GenerationWaits.gaveUp = false;
    }

    @Test
    void aChunkThatNeverComesEndsTheWait() {
        GenerationWaits.limitNanos = TimeUnit.MILLISECONDS.toNanos(50);
        GenerationWaits.laterNanos = TimeUnit.MILLISECONDS.toNanos(5);
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            for (int i = 0; i < 3; i++) {
                var e = assertThrows(IllegalStateException.class, () -> GenerationWaits.chunk(new CompletableFuture<>(), 3, -4));
                assertTrue(e.getMessage().contains("3 -4"));
            }
        });
        assertTrue(GenerationWaits.gaveUp);
        org.kylebeep.legacyconnector.core.WorldStateReset.serverStopped();
        org.junit.jupiter.api.Assertions.assertFalse(GenerationWaits.gaveUp, "the next world waits the full time again");
    }

    @Test
    void anUnloadedChunkIsAnErrorAsInTheGame() {
        assertThrows(IllegalStateException.class, () -> GenerationWaits.chunk(CompletableFuture.completedFuture(ChunkResult.error("Unloaded chunk")), 0, 0));
    }
}
