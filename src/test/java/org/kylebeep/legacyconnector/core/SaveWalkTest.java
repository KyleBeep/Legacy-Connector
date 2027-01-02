package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** A mod's save code that moves an entity out of the walked section neither ends the walk nor reaches the sections before it is over. */
class SaveWalkTest {
    @Test
    void anEntityMayLeaveItsSectionWhileItIsAskedWhetherItIsSaved() {
        List<String> first = new ArrayList<>(List.of("leader", "member", "other"));
        List<String> second = new ArrayList<>(List.of("far"));
        Predicate<String> partyLeader = e -> {
            if ("leader".equals(e)) {
                first.remove("member");
                second.add("member");
            }
            return true;
        };
        assertThrows(java.util.ConcurrentModificationException.class, () -> first.stream().filter(partyLeader).toList(), "the game's own walk");
        first.add(1, "member");
        second.remove("member");
        assertEquals(List.of("leader", "member", "other", "far"), SaveWalk.entities(List.of(first, second).stream(), List::stream, partyLeader).toList());
    }

    @Test
    void aMoveDuringTheWalkRunsOnceWhenItEnds() {
        List<String> ran = new ArrayList<>();
        Object holder = new Object();
        assertFalse(SaveWalk.hold(holder, () -> ran.add("at once")), "no walk: the move is not held");
        SaveWalk.holding(() -> SaveWalk.holding(() -> {
            assertTrue(SaveWalk.hold(holder, () -> ran.add("away")));
            assertTrue(SaveWalk.hold(holder, () -> ran.add("back")));
            assertEquals(List.of(), ran);
            return null;
        }));
        assertEquals(List.of("back"), ran);
        assertThrows(IllegalStateException.class, () -> SaveWalk.holding(() -> {
            SaveWalk.hold(holder, () -> ran.add("after a failed walk"));
            throw new IllegalStateException();
        }));
        assertEquals(List.of("back", "after a failed walk"), ran);
        assertFalse(SaveWalk.hold(holder, () -> ran.add("at once")));
    }
}
