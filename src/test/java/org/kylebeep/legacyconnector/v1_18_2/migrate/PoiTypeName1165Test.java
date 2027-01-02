package org.kylebeep.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Up to 1.18.2 {@code PoiType.toString()} was the name: mods register the type under it. */
class PoiTypeName1165Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void anUnregisteredTypeSaysItsName() {
        var type = Villagers1182.newPoiType("sky_gatekeeper", Set.of(), 1, 1);
        assertEquals("sky_gatekeeper", Members1182.poiToString(type));
        var other = Villagers1182.newPoiType("sky_other", Set.of(), 1, 1);
        assertEquals("sky_other", Members1182.poiToString(other));
    }
}
