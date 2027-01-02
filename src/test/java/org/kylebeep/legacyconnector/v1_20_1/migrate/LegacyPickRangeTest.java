package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LegacyPickRangeTest {
    @Test
    void anUnchangedAnswerLeavesBothReaches() {
        assertEquals(4.5, LegacyPickRange.reach(4.5, 4.5F, 4.5F));
        assertEquals(3.0, LegacyPickRange.reach(3.0, 4.5F, 4.5F));
    }

    @Test
    void aScaledAnswerScalesBlockAndEntityReachAlike() {
        assertEquals(9.0, LegacyPickRange.reach(4.5, 9F, 4.5F), 1e-6);
        assertEquals(6.0, LegacyPickRange.reach(3.0, 9F, 4.5F), 1e-6);
    }
}
