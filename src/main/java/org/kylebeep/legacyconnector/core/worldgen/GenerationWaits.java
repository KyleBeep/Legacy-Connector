package org.kylebeep.legacyconnector.core.worldgen;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * A legacy generator that reads the real level where the chunk is still being generated. The chunk is finished only after the generator has returned, so both
 * waited for ever and the world never opened (#770). The read gives up after a while instead: the generator fails, which is logged with its mod
 * ({@link GenerationFailures}), and the world goes on. The limit is long, because a server that is only slow still answers.
 */
public final class GenerationWaits {
    static long limitNanos = TimeUnit.SECONDS.toNanos(30); // the tests shorten these
    /** After the first read that got no answer: the next ones will not either, and a world has many chunks. */
    static long laterNanos = TimeUnit.SECONDS.toNanos(2);
    static volatile boolean gaveUp;

    static {
        org.kylebeep.legacyconnector.core.WorldStateReset.onServerStopped(() -> gaveUp = false); // the next world gets the long limit again
    }

    private GenerationWaits() {}

    public static ChunkAccess chunk(CompletableFuture<ChunkResult<ChunkAccess>> chunk, int x, int z) {
        ChunkResult<ChunkAccess> result;
        try {
            result = chunk.get(gaveUp ? laterNanos : limitNanos, TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            gaveUp = true;
            throw new IllegalStateException("A generator read chunk " + x + " " + z + " from the finished world while it was still being generated");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for chunk " + x + " " + z, e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Chunk " + x + " " + z + " failed", e.getCause());
        }
        ChunkAccess answer = result.orElse(null);
        if (answer == null) throw new IllegalStateException("Chunk not there when requested: " + result.getError());
        return answer;
    }
}
