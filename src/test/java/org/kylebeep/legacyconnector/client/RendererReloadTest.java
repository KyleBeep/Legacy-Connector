package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RendererReloadTest {
    private final List<Runnable> tasks = new ArrayList<>();
    private int reloads;

    @Test
    void outsideADrawItRunsAtOnce() {
        RendererReload.request(true, tasks::add, () -> reloads++);
        assertEquals(1, reloads);
        assertEquals(0, tasks.size());
    }

    @Test
    void insideADrawItWaitsAndRunsOnce() {
        for (int i = 0; i < 3; i++) RendererReload.request(false, tasks::add, () -> reloads++);
        assertEquals(0, reloads);
        assertEquals(1, tasks.size());
        tasks.remove(0).run();
        assertEquals(1, reloads);
        RendererReload.request(false, tasks::add, () -> reloads++);
        assertEquals(1, tasks.size(), "a later request waits for a reload of its own");
        tasks.remove(0).run();
        assertEquals(2, reloads);
    }
}
