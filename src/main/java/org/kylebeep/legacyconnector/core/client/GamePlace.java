package org.kylebeep.legacyconnector.core.client;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * The place of the game's own framebuffer, a field that old mods write ({@code Minecraft.framebuffer} in 1.12.2, {@code framebufferMc} in 1.7.10). What was
 * written last is what the game answers and draws into. Here the game keeps its target, so a mod's framebuffer that is still in the place when a frame
 * starts stands for the screen. One that is there for a while only (a second view, then the old one is written back) keeps its own picture, and one that
 * leaves the place is the mod's own again.
 */
public final class GamePlace<F> {
    /** What happens to a mod's framebuffer. */
    public interface Use<F> {
        /** It is the screen from now on. */
        void stand(F framebuffer);

        /** It was the screen and is the mod's own again. */
        void leave(F framebuffer);
    }

    private static final List<GamePlace<?>> WRITTEN = new CopyOnWriteArrayList<>();

    private final Supplier<F> make;
    private final Use<F> use;
    private F game;
    private F current;
    private boolean stands;

    /** @param make the game's own framebuffer, asked for once */
    public GamePlace(Supplier<F> make, Use<F> use) {
        this.make = make;
        this.use = use;
    }

    /** What is in the place: the game's own one, or the one a mod wrote last. */
    public synchronized F current() {
        if (game == null) game = make.get();
        return current == null ? game : current;
    }

    /** Whether the game's own one is in the place. */
    public synchronized boolean isGames() {
        return current() == game;
    }

    public synchronized void write(F value) {
        F before = current();
        if (value == null || value == before) return;
        boolean stood = stands;
        stands = false;
        current = value;
        if (stood) use.leave(before);
        if (value != game && !WRITTEN.contains(this)) WRITTEN.add(this);
    }

    private synchronized void stand() {
        if (stands || isGames()) return;
        stands = true;
        use.stand(current);
    }

    /** A frame starts. */
    public static void frame() {
        if (WRITTEN.isEmpty()) return;
        for (var place : WRITTEN) {
            WRITTEN.remove(place);
            place.stand();
        }
    }
}
