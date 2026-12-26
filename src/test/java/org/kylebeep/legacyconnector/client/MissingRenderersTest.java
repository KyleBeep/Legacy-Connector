package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MissingRenderersTest {
    @Test
    void aRendererThatCameLateIsNotMissing() {
        assertEquals(List.of("seat", "spirit"),
                MissingRenderers.still(List.of("scarecrow", "seat", "spirit"), Map.of("scarecrow", "its own", "seat", "none"), "none"::equals));
    }
}
