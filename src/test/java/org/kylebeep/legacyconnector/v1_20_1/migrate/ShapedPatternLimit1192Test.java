package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ShapedPatternLimit1192Test {
    @Test
    void theLargestAcceptedSizeIsFoundFromThreeOn() {
        assertEquals(3, ShapedPatternLimit1192.largest(n -> false));
        assertEquals(9, ShapedPatternLimit1192.largest(n -> n <= 9));
        assertEquals(32, ShapedPatternLimit1192.largest(n -> true), "a hook that lifts the limit altogether");
    }

    @Test
    void aProbePatternHasTheRowsAndColumnsAsked() {
        assertEquals("[\"xx\",\"xx\",\"xx\"]", ShapedPatternLimit1192.pattern(3, 2).toString());
    }
}
