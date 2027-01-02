package org.kylebeep.legacyconnector.core.drive;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NotLoadedTest {
    @Test
    void aDrivenModThatDidNotLoadIsSaidWithItsReason() {
        Map<String, String> failed = Map.of("a", "Legacy mod A (1.7.10, from a.jar) failed during preInit: needs B\n  more", "other", "x");
        assertEquals(List.of("DRIVE FAILED: the driven mod a did not load: failed during preInit: needs B",
                        "DRIVE FAILED: the driven mod empty did not load: nothing is registered under its id"),
                NotLoaded.lines(Set.of("a", "empty", "fine"), failed, "fine"::equals));
        // a drive of all mods has every failed one to say
        assertEquals(2, NotLoaded.lines(Set.of(), failed, id -> true).size());
        assertEquals(List.of(), NotLoaded.lines(Set.of(), Map.of(), id -> false));
    }
}
