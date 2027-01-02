package org.kylebeep.legacyconnector.core.network;

/**
 * What a server-side {@code openGui} does with the element the mod's {@code IGuiHandler} built. FML 1.4.7, 1.7.10 and 1.12.2 send the
 * client nothing for a null element: a screen with no container is one the mod opens on the client's side itself.
 */
public enum ServerGuiAnswer {
    /** A container: hosted by a menu, whose opening builds the client's screen. */
    MENU,
    /** Something else, as a screen a single-world handler built: the client is told to build its own (FML would have failed on it). */
    CLIENT,
    /** Null: nothing. */
    NOTHING;

    public static ServerGuiAnswer of(Object element, Class<?> container) {
        if (element == null) return NOTHING;
        return container.isInstance(element) ? MENU : CLIENT;
    }
}
