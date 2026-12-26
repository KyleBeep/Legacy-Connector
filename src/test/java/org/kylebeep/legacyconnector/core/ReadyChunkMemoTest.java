package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** What the memo of ready chunks remembers: a holder only for the very map it was found in. */
class ReadyChunkMemoTest {
    private final ReadyChunkMemo.Slots<Object> slots = new ReadyChunkMemo.Slots<>();
    private final Object map = new Object(), a = new Object(), b = new Object();

    @Test
    void answersOnlyTheChunkItWasToldOf() {
        slots.put(map, 10L, 0, 0, a);
        slots.put(map, 11L, 1, 0, b);
        assertSame(a, slots.get(map, 10L, 0, 0));
        assertSame(b, slots.get(map, 11L, 1, 0));
        assertNull(slots.get(map, 12L, 2, 0), "the same slot, another chunk");
        assertNull(slots.get(map, 13L, 0, 1));
    }

    @Test
    void forgetsEverythingWithTheMap() {
        slots.put(map, 10L, 0, 0, a);
        slots.put(map, 11L, 1, 0, b);
        Object loadedOrUnloaded = new Object(); // the game replaces the map when a chunk comes or goes; another dimension has its own
        assertNull(slots.get(loadedOrUnloaded, 10L, 0, 0));
        slots.put(loadedOrUnloaded, 10L, 0, 0, b);
        assertSame(b, slots.get(loadedOrUnloaded, 10L, 0, 0));
        assertNull(slots.get(loadedOrUnloaded, 11L, 1, 0), "of the old map");
        assertNull(slots.get(map, 10L, 0, 0));
    }
}
