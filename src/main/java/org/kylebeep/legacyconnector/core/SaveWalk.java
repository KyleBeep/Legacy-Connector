package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * The game's walk over the entities of a chunk to save them runs mods' code: whether an entity is saved at all, and what it writes. An old mod changes
 * the world from there. Chocolate Quest's party leader writes its members with their positions made relative to its own and puts them back afterwards,
 * which moved them out of the very section list the game was walking and ended the server. Up to 1.16.5 a move only wrote fields; the chunk's lists
 * followed with the entity's next tick.
 *
 * <p>So the walk goes over a copy of the lists, made before any mod code runs, and a move to another section made during it is held until it ends: a
 * position that is put back changes nothing.</p>
 */
public final class SaveWalk {
    private SaveWalk() {}

    /** Walks open on any thread: every move of every entity asks, so the usual answer has to cost nothing. */
    private static volatile int open;
    /** The held moves of this thread's walk, by what holds the entity in its section. */
    private static final ThreadLocal<Map<Object, Runnable>> HELD = new ThreadLocal<>();

    public static <R> R holding(Supplier<R> walk) {
        if (HELD.get() != null) return walk.get();
        Map<Object, Runnable> held = new LinkedHashMap<>();
        HELD.set(held);
        count(1);
        try {
            return walk.get();
        } finally {
            HELD.remove();
            count(-1);
            held.values().forEach(Runnable::run);
        }
    }

    private static synchronized void count(int by) {
        open += by;
    }

    /** Whether a walk of this thread keeps this move: {@code move} then runs once when it ends. */
    public static boolean hold(Object holder, Runnable move) {
        if (open == 0) return false;
        Map<Object, Runnable> held = HELD.get();
        if (held == null) return false;
        held.put(holder, move);
        return true;
    }

    /** The entities of the sections that are saved. All lists are read before the first entity is asked. */
    public static <S, E> Stream<E> entities(Stream<S> sections, Function<? super S, Stream<E>> of, Predicate<? super E> saved) {
        List<E> all = new ArrayList<>();
        for (S section : sections.toList()) of.apply(section).forEach(all::add);
        return all.stream().filter(saved);
    }
}
