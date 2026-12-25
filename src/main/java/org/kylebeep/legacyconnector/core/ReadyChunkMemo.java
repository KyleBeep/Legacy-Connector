package org.kylebeep.legacyconnector.core;

import java.lang.ref.WeakReference;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * {@link ReadyChunks#ready} for the server thread, without looking up the chunk's holder again while a mod reads block after block of the same few chunks.
 *
 * <p>Nothing is assumed to last. The game never changes the map of visible holders, it puts a new one in its place, so a holder found in that very map
 * is still the one it answers; and whether the holder's chunk is ready is asked of the holder every time. A holder that did not come from the map (another
 * mod answers the lookup, or keeps its chunks elsewhere) is not remembered. The references are weak: an unloaded chunk or level is not held here.
 */
public final class ReadyChunkMemo {
    private final Slots<ChunkHolder> slots = new Slots<>();

    public boolean ready(ServerLevel level, int cx, int cz) {
        long key = ChunkPos.asLong(cx, cz);
        var chunks = level.getChunkSource().chunkMap;
        if (chunks == null) return ReadyChunks.ready(level, cx, cz); // a level built without one (tests): nothing to remember by
        var visible = chunks.visibleChunkMap;
        ChunkHolder known = slots.get(visible, key, cx, cz);
        if (known != null && full(known)) return true;
        if (!ReadyChunks.ready(level, cx, cz)) return false;
        ChunkHolder holder = visible.get(key);
        if (holder != null && holder != known && full(holder) && ReadyChunks.holder(level, cx, cz) == holder) slots.put(visible, key, cx, cz, holder);
        return true;
    }

    private static boolean full(ChunkHolder holder) {
        return holder.getChunkIfPresent(ChunkStatus.FULL) instanceof LevelChunk;
    }

    /** Four entries, so that reads across a chunk border or corner do not push each other out. */
    static final class Slots<H> {
        private WeakReference<Object> map = new WeakReference<>(null);
        private final long[] keys = new long[4];
        @SuppressWarnings("unchecked")
        private final WeakReference<H>[] holders = new WeakReference[4];

        H get(Object visible, long key, int cx, int cz) {
            if (map.get() != visible) return null;
            int i = slot(cx, cz);
            return holders[i] == null || keys[i] != key ? null : holders[i].get();
        }

        void put(Object visible, long key, int cx, int cz, H holder) {
            if (map.get() != visible) {
                java.util.Arrays.fill(holders, null);
                map = new WeakReference<>(visible);
            }
            int i = slot(cx, cz);
            keys[i] = key;
            holders[i] = new WeakReference<>(holder);
        }

        private static int slot(int cx, int cz) {
            return cx & 1 | (cz & 1) << 1;
        }
    }
}
