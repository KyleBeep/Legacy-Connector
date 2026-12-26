package org.kylebeep.legacyconnector.core.worldgen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * What a mod changed in the old overworld's biome map. Up to 1.12 a mod could put layers of its own over the map ({@code WorldTypeEvent.InitBiomeGens})
 * instead of listing its biome in {@code BiomeManager}: BuildCraft's oil desert and oil ocean generate this way only. The modern overworld has no such
 * map, so it is read here with and without the mods' layers, and what they put in the place of which biome is placed like a listed biome.
 */
public final class BiomeMapEdits {
    /**
     * Windows a side, their size and the distance between them. Many small ones far apart: an edit may hang on a noise that peaks once in thousands of
     * cells, and only where the right biome is there too (BuildCraft's oil ocean).
     */
    private static final int WINDOWS = 128, SIZE = 4, STEP = 1031;
    /** One window in so many says how common the biomes of the unchanged map are; elsewhere that map is read only where a mod's biome stands. */
    private static final int COUNTED = 8;

    private BiomeMapEdits() {}

    /**
     * The edits of one old version, read once. Reading takes seconds (some twenty thousand windows through every layer), and the first who asks is the
     * render thread opening a world: {@link #ahead} reads them on a thread of its own as soon as the mods are loaded. Always one thread at a time, as the
     * layers keep state.
     */
    public static final class Reading {
        private final java.util.function.Supplier<java.util.function.Supplier<List<Edit>>> layers;
        private java.util.concurrent.FutureTask<List<Edit>> task;
        private boolean any;

        /** {@code layers} builds the map's layers and says how to read them; null when no mod has a layer of its own. */
        public Reading(java.util.function.Supplier<java.util.function.Supplier<List<Edit>>> layers) {
            this.layers = layers;
        }

        private synchronized java.util.concurrent.FutureTask<List<Edit>> task() {
            if (task == null) {
                var read = layers.get();
                any = read != null;
                task = new java.util.concurrent.FutureTask<>(any ? read::get : List::of);
            }
            return task;
        }

        /** Starts reading in the background. */
        public void ahead() {
            var reading = task();
            if (!any) return;
            Thread thread = new Thread(reading, "Legacy biome map");
            thread.setDaemon(true);
            thread.setContextClassLoader(Thread.currentThread().getContextClassLoader());
            thread.start();
        }

        /** The edits, read here unless that is done or going on. */
        public List<Edit> get() {
            var reading = task();
            reading.run(); // does nothing when another thread reads or has read
            boolean interrupted = false;
            try {
                while (true) {
                    try {
                        return reading.get();
                    } catch (InterruptedException e) {
                        interrupted = true;
                    }
                }
            } catch (java.util.concurrent.ExecutionException e) {
                throw new IllegalStateException(e.getCause());
            } finally {
                if (interrupted) Thread.currentThread().interrupt();
            }
        }
    }

    /** The biome ids of a part of the map ({@code GenLayer.getInts}). */
    @FunctionalInterface
    public interface BiomeMap {
        int[] read(int x, int z, int width, int depth);
    }

    /** A mod's biome that took {@code share} (0 to 1) of the area of biome {@code replaced}. */
    public record Edit(int biome, int replaced, double share) {
        /** As the weight of a {@code BiomeManager} entry beside its analog, which keeps {@link BiomePlacement#ANALOG_WEIGHT}. At least 1. */
        public int weight() {
            double kept = Math.max(1 - share, 1.0E-3);
            return (int) Math.max(1, Math.min(1000, Math.round(BiomePlacement.ANALOG_WEIGHT * share / kept)));
        }
    }

    /** The biomes {@code mods} says are a mod's that stand in {@code after} where {@code before} has another. */
    public static List<Edit> between(BiomeMap before, BiomeMap after, IntPredicate mods) {
        Map<Integer, Integer> area = new HashMap<>();
        Map<Integer, Map<Integer, Integer>> taken = new java.util.TreeMap<>();
        for (int i = 0; i < WINDOWS * WINDOWS; i++) {
            int x = (i % WINDOWS - WINDOWS / 2) * STEP, z = (i / WINDOWS - WINDOWS / 2) * STEP;
            int[] is = after.read(x, z, SIZE, SIZE).clone(); // the old games hand out pooled arrays
            boolean counted = i % COUNTED == i / WINDOWS % COUNTED, changed = false;
            for (int j = 0; j < SIZE * SIZE && !changed; j++) changed = mods.test(is[j]);
            if (!counted && !changed) continue;
            int[] was = before.read(x, z, SIZE, SIZE);
            for (int j = 0; j < SIZE * SIZE; j++) {
                if (counted) area.merge(was[j], 1, Integer::sum);
                if (is[j] != was[j] && mods.test(is[j])) taken.computeIfAbsent(is[j], k -> new java.util.TreeMap<>()).merge(was[j], 1, Integer::sum);
            }
        }
        List<Edit> out = new ArrayList<>();
        taken.forEach((biome, places) -> places.forEach((replaced, n) -> {
            double all = Math.max(n, COUNTED * (double) area.getOrDefault(replaced, 0));
            out.add(new Edit(biome, replaced, n / all));
        }));
        return out;
    }
}
