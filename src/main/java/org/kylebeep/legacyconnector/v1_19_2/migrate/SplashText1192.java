package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.lang.reflect.Field;
import net.minecraft.client.gui.components.SplashRenderer;

/** What 1.19.2's title screen passed to its own draw of the splash text, for hooks on that call ({@code forward/1.20.1/mixin-targets.tsv}). */
public final class SplashText1192 {
    private SplashText1192() {}

    public static String text(SplashRenderer splash) {
        try {
            Field text = SplashRenderer.class.getDeclaredField("splash");
            text.setAccessible(true);
            return (String) text.get(splash);
        } catch (ReflectiveOperationException e) {
            return "";
        }
    }

    /** The row of that draw, relative to the turned pose. */
    public static int row() {
        return -8;
    }
}
