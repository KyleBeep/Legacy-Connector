package org.kylebeep.legacyconnector.core.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ServerGuiAnswerTest {
    @Test
    void aNullElementOpensNothing() {
        assertEquals(ServerGuiAnswer.NOTHING, ServerGuiAnswer.of(null, Number.class));
    }

    @Test
    void aContainerIsAMenuAndAnythingElseTheClientsOwn() {
        assertEquals(ServerGuiAnswer.MENU, ServerGuiAnswer.of(1, Number.class));
        assertEquals(ServerGuiAnswer.CLIENT, ServerGuiAnswer.of("a screen", Number.class));
    }
}
