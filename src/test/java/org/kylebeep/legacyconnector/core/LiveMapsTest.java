package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The live tables are the HashMaps they were in the old games. */
class LiveMapsTest {
    private final Map<String, Integer> store = new HashMap<>(Map.of("a", 1, "b", 2));
    private final Map<String, Integer> view = LiveMaps.map(() -> store, store::put, store::remove);

    @Test
    @SuppressWarnings("unchecked")
    void aModMayCopyItAsAHashMap() {
        Map<String, Integer> copy = (Map<String, Integer>) ((HashMap<String, Integer>) view).clone();
        assertEquals(Map.of("a", 1, "b", 2), copy);
        store.put("c", 3);
        copy.remove("a");
        assertEquals(2, store.size() - 1);
        assertFalse(copy.containsKey("c"), "the copy stands alone");
        assertTrue(store.containsKey("a"));
    }

    @Test
    void readsAndWritesGoToTheStore() {
        store.put("c", 3);
        assertEquals(3, view.get("c"));
        assertEquals(store, view);
        assertEquals(store.hashCode(), view.hashCode());
        assertNull(view.put("d", 4));
        assertEquals(4, view.computeIfAbsent("d", k -> 9));
        assertEquals(5, view.computeIfAbsent("e", k -> 5));
        assertEquals(6, view.merge("e", 1, Integer::sum));
        assertEquals(6, store.get("e"));
        assertEquals(1, view.remove("a"));
        assertTrue(view.keySet().remove("b"));
        assertEquals(Map.of("c", 3, "d", 4, "e", 6), store);
        view.replaceAll((k, v) -> v * 2);
        assertEquals(12, store.get("e"));
        view.clear();
        assertTrue(store.isEmpty() && view.isEmpty());
    }
}
