package org.kylebeep.legacyconnector.core;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * Arguments of a translatable text. Up to 1.20.2 anything was one, null too, and was shown and sent as {@code String.valueOf}; the game here throws for
 * what is not a component, number, boolean or string.
 */
public final class TranslationArgs {
    private TranslationArgs() {}

    /** The array itself when the game takes all of it, else a copy with the others as their text. A null array stays null. */
    public static Object[] sendable(Object[] args) {
        if (args == null) return null;
        Object[] out = null;
        for (int i = 0; i < args.length; i++) {
            Object a = args[i];
            if (a instanceof Component || TranslatableContents.isAllowedPrimitiveArgument(a)) continue;
            if (out == null) out = java.util.Arrays.copyOf(args, args.length, Object[].class); // not the array's own type: a String goes in
            out[i] = String.valueOf(a);
        }
        return out == null ? args : out;
    }
}
