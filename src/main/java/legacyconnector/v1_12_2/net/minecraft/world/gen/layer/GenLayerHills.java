package legacyconnector.v1_12_2.net.minecraft.world.gen.layer;

import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;

/** Hilly variants inside larger biomes (one in three, plus where the river noise allows). */
public class GenLayerHills extends GenLayer {
    private final GenLayer riverLayer;

    public GenLayerHills(long seed, GenLayer biomes, GenLayer rivers) {
        super(seed);
        this.parent = biomes;
        this.riverLayer = rivers;
    }

    /** Asked for on every river line: the list of biomes is not walked each time. */
    private final java.util.Map<Integer, Integer> mutations = new java.util.concurrent.ConcurrentHashMap<>();

    // No initWorldGenSeed here, as in the original: the zooms over the river noise that only this layer reads keep the seed 0.

    private static int hills(int b) {
        if (b == id(Biomes.DESERT)) return id(Biomes.DESERT_HILLS);
        if (b == id(Biomes.FOREST)) return id(Biomes.FOREST_HILLS);
        if (b == id(Biomes.BIRCH_FOREST)) return id(Biomes.BIRCH_FOREST_HILLS);
        if (b == id(Biomes.ROOFED_FOREST)) return id(Biomes.PLAINS);
        if (b == id(Biomes.TAIGA)) return id(Biomes.TAIGA_HILLS);
        if (b == id(Biomes.REDWOOD_TAIGA)) return id(Biomes.REDWOOD_TAIGA_HILLS);
        if (b == id(Biomes.COLD_TAIGA)) return id(Biomes.COLD_TAIGA_HILLS);
        if (b == id(Biomes.ICE_PLAINS)) return id(Biomes.ICE_MOUNTAINS);
        if (b == id(Biomes.JUNGLE)) return id(Biomes.JUNGLE_HILLS);
        if (b == id(Biomes.OCEAN)) return id(Biomes.DEEP_OCEAN);
        if (b == id(Biomes.EXTREME_HILLS)) return id(Biomes.EXTREME_HILLS_WITH_TREES);
        if (b == id(Biomes.SAVANNA)) return id(Biomes.SAVANNA_PLATEAU);
        if (biomesEqualOrMesaPlateau(b, id(Biomes.MESA_ROCK))) return id(Biomes.MESA);
        return b;
    }

    @Override
    public int[] getInts(int x, int z, int w, int h) {
        int pw = w + 2;
        int[] in = parent.getInts(x - 1, z - 1, pw, h + 2);
        int[] river = riverLayer.getInts(x - 1, z - 1, pw, h + 2);
        int[] out = IntCache.getIntCache(w * h);
        for (int i = 0; i < h; i++) {
            for (int j = 0; j < w; j++) {
                initChunkSeed(j + x, i + z);
                int c = in[j + 1 + (i + 1) * pw];
                int r = river[j + 1 + (i + 1) * pw];
                boolean noise = (r - 2) % 29 == 0;
                if (c != 0 && r >= 2 && (r - 2) % 29 == 1 && !mutation(c)) {
                    out[j + i * w] = mutated(c, c);
                } else if (nextInt(3) != 0 && !noise) {
                    out[j + i * w] = c;
                } else {
                    int hill = c == id(Biomes.PLAINS) ? (nextInt(3) == 0 ? id(Biomes.FOREST_HILLS) : id(Biomes.FOREST))
                            : c == id(Biomes.DEEP_OCEAN) && nextInt(3) == 0 ? (nextInt(2) == 0 ? id(Biomes.PLAINS) : id(Biomes.FOREST))
                            : hills(c);
                    if (noise && hill != c) hill = mutated(hill, c);
                    if (hill == c) {
                        out[j + i * w] = c;
                    } else {
                        int same = 0;
                        if (biomesEqualOrMesaPlateau(in[j + 1 + i * pw], c)) same++;
                        if (biomesEqualOrMesaPlateau(in[j + 2 + (i + 1) * pw], c)) same++;
                        if (biomesEqualOrMesaPlateau(in[j + (i + 1) * pw], c)) same++;
                        if (biomesEqualOrMesaPlateau(in[j + 1 + (i + 2) * pw], c)) same++;
                        out[j + i * w] = same >= 3 ? hill : c;
                    }
                }
            }
        }
        return out;
    }

    private static boolean mutation(int biome) {
        Biome b = Biome.getBiome(biome);
        return b != null && b.isMutation();
    }

    /** The number of the mutated kind of a biome (Sunflower Plains, Ice Spikes, ...), {@code otherwise} without one. */
    private int mutated(int biome, int otherwise) {
        return mutations.computeIfAbsent(biome, b -> {
            Biome kind = Biome.getMutationForBiome(Biome.getBiome(b));
            return kind == null ? -1 : id(kind);
        }) instanceof Integer found && found >= 0 ? found : otherwise;
    }
}
