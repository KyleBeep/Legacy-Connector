package org.kylebeep.legacyconnector.client;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * A legacy mod's "rebuild every chunk" ({@code RenderGlobal.loadRenderers}). A renderer that asks for it while it draws has the turn of the legacy
 * renderers, and the modern reload may wait for the chunk builder threads to end (Sodium joins them), one of which can be waiting for that same turn:
 * the game would stand still. So such a request, and one from another thread, waits for the render thread's next task; any other runs at once.
 */
public final class RendererReload {
    private static final AtomicBoolean WAITING = new AtomicBoolean();

    private RendererReload() {}

    public static void request() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        boolean now = mc.isSameThread() && !org.kylebeep.legacyconnector.v1_7_10.client.RenderContext.active();
        request(now, mc::tell, () -> {
            if (mc.levelRenderer != null) mc.levelRenderer.allChanged();
        });
    }

    /** Several requests that wait are one reload. */
    static void request(boolean now, Consumer<Runnable> later, Runnable reload) {
        if (now) {
            reload.run();
            return;
        }
        if (!WAITING.compareAndSet(false, true)) return;
        later.accept(() -> {
            WAITING.set(false);
            reload.run();
        });
    }
}
