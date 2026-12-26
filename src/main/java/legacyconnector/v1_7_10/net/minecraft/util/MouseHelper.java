package legacyconnector.v1_7_10.net.minecraft.util;

/** Mouse movement since the last frame (1.7.10 grabbed the mouse through this). */
public class MouseHelper {
    public int deltaX;
    public int deltaY;

    /** Captures the mouse again for playing (no screen open). */
    public void grabMouseCursor() {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) Client.grabMouseCursor();
        mcc$resetCursor();
    }

    /**
     * Frees the cursor (centred) while playing: mods do this for in-game menus picked with the mouse (Thaumcraft's focus
     * radial, held on the focus key).
     */
    public void ungrabMouseCursor() {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) Client.ungrabMouseCursor();
        mcc$resetCursor();
    }

    public void mouseXYChange() {
        deltaX = 0;
        deltaY = 0;
        if (!net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) return;
        try {
            deltaX = org.kylebeep.legacyconnector.core.client.MouseMotion.Client.dx();
            deltaY = org.kylebeep.legacyconnector.core.client.MouseMotion.Client.dy();
        } catch (RuntimeException | LinkageError e) {
            // no window (tests)
        }
    }

    /** Client-only Minecraft/MouseHandler access in its own class so a dedicated server never loads {@code Minecraft} while verifying {@link MouseHelper}. */
    @net.neoforged.api.distmarker.OnlyIn(net.neoforged.api.distmarker.Dist.CLIENT)
    private static final class Client {
        static void grabMouseCursor() {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.screen == null && mc.isWindowActive()) mc.mouseHandler.grabMouse();
        }

        static void ungrabMouseCursor() {
            net.minecraft.client.Minecraft.getInstance().mouseHandler.releaseMouse();
        }
    }

    private void mcc$resetCursor() {
        deltaX = 0;
        deltaY = 0;
        org.kylebeep.legacyconnector.core.client.MouseMotion.GAME.reset();
    }
}
