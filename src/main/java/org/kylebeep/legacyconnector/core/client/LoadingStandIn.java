package org.kylebeep.legacyconnector.core.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.event.ClientPauseChangeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * A mod's own picture in place of "loading terrain", on joining a world and on every change of dimension. Up to Minecraft 1.18.1 the client closed whatever
 * screen was up when the player's position arrived ({@code ClientPacketListener.handleMovePlayer}: {@code setScreen(null)}), so such a screen never closed
 * itself. Since 1.18.2 the game's loading screen does that, and a screen in its place stayed for ever. It now goes when the one it stands for would have gone:
 * the ground is there, or 30 seconds have passed.
 *
 * <p>A mod may also want no screen at all: the player still waits for the ground ({@code LocalPlayerArrivalMixin}).
 *
 * <p>The game does not pause behind it. The game's own loading screen does not pause either, and a paused server sends no ground.
 */
public final class LoadingStandIn {
    private static final long LONGEST = 30_000L;
    private static boolean listening;
    private static Screen shown;
    private static ReceivingLevelScreen meant;
    private static long since;

    private LoadingStandIn() {}

    /** A mod's listener answered {@code event} with {@code screen}. */
    public static void answered(ScreenEvent.Opening event, Screen screen) {
        // the event a closing screen is announced with names that screen twice: what a mod opens after the loading screen stays
        if (event.getScreen() == event.getCurrentScreen() || !(event.getScreen() instanceof ReceivingLevelScreen loading)) return;
        if (screen instanceof ReceivingLevelScreen) return;
        shown = screen;
        meant = loading;
        since = System.currentTimeMillis();
        if (listening) return;
        listening = true;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((ClientPauseChangeEvent.Pre e) -> {
            if (e.isPaused() && isUp(Minecraft.getInstance().screen)) e.setCanceled(true);
        });
    }

    /**
     * A mod's listener cancelled {@code event}. The old game then went on with the screen it had, and closed that one when the player's position arrived. The
     * modern game has put up a loading screen of its own before, which only the cancelled one would have replaced: nothing is shown instead.
     *
     * @return whether that is done; else the event is to be cancelled
     */
    public static boolean withheld(ScreenEvent.Opening event) {
        if (event.getScreen() == event.getCurrentScreen() || !(event.getScreen() instanceof ReceivingLevelScreen)) return false;
        Minecraft mc = Minecraft.getInstance();
        Screen now = mc == null ? event.getCurrentScreen() : mc.screen; // a listener may have opened one of its own; no client in a unit test
        boolean nothing = now == null || now instanceof ReceivingLevelScreen;
        answered(event, nothing ? null : now);
        if (nothing) event.setNewScreen(null);
        return nothing;
    }

    /**
     * Whether the clients of 1.12.2 and older opened "Downloading terrain" where the modern one opens its loading screen: on joining, and in another dimension
     * once the new world is there ({@code NetHandlerPlayClient.handleJoinGame}, {@code handleRespawn}). The modern game opens it before that too, with the world
     * that is left, and after a death in the same dimension. Both had written the new dimension to the player who was still the old one.
     */
    public static boolean arrives() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return true; // a unit test
        if (mc.level == null || mc.player == null || !arrives(mc.player.level() != mc.level, mc.player.tickCount)) return false;
        org.kylebeep.legacyconnector.core.WrittenDimension.arrives(mc.player, mc.level);
        return true;
    }

    static boolean arrives(boolean otherWorld, int playerTicks) {
        return otherWorld || playerTicks == 0;
    }

    /** Whether the game is loading behind a mod's picture, or behind no screen because a mod wanted none. */
    public static boolean loading(Screen now) {
        return meant != null && (shown == null || shown == now);
    }

    /** Whether {@code screen} is a mod's picture the game is still loading behind. */
    public static boolean isUp(Screen screen) {
        return screen != null && screen == shown;
    }

    private static void tick(Minecraft mc) {
        if (meant == null) return;
        boolean up = isUp(mc.screen);
        if (mc.level != null && loading(mc.screen) && !over(meant.levelReceived.getAsBoolean(), System.currentTimeMillis() - since)) return;
        shown = null;
        meant = null;
        if (up && mc.level != null) mc.setScreen(null);
    }

    static boolean over(boolean received, long millis) {
        return received || millis > LONGEST;
    }
}
