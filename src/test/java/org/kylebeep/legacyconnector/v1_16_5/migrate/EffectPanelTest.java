package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 1.21.1 puts an effect's icon 7 right of its panel's edge, and 6 in the narrow list beside a wide inventory. */
class EffectPanelTest {
    @Test
    void thePanelsEdgeInBothLists() {
        assertEquals(300, Client1165.effectPanel(307, 300));
        assertEquals(300, Client1165.effectPanel(306, 300));
        assertEquals(320, Client1165.effectPanel(327, 300), "moved by a mod");
    }
}
