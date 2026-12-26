package legacyconnector.v1_12_2.net.minecraft.world.gen.layer;

import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeJungle;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeMesa;

/** Beaches, stone beaches, cold beaches and mushroom shores where land meets ocean. */
public class GenLayerShore extends GenLayerNeighbors {
    public GenLayerShore(long seed, GenLayer parent) {
        super(seed, parent);
    }

    @Override
    int transform(int c, int n, int e, int w, int s, int nw, int ne, int sw, int se) {
        if (c == id(Biomes.MUSHROOM_ISLAND)) {
            int ocean = id(Biomes.OCEAN);
            return n == ocean || e == ocean || w == ocean || s == ocean ? id(Biomes.MUSHROOM_ISLAND_SHORE) : c;
        }
        boolean ocean = isBiomeOceanic(n) || isBiomeOceanic(e) || isBiomeOceanic(w) || isBiomeOceanic(s);
        Biome biome = Biome.getBiome(c);
        if (biome != null && biome.getBiomeClass() == BiomeJungle.class) {
            if (!jungles(n) || !jungles(e) || !jungles(w) || !jungles(s)) return id(Biomes.JUNGLE_EDGE);
            return ocean ? id(Biomes.BEACH) : c;
        }
        if (c == id(Biomes.EXTREME_HILLS) || c == id(Biomes.EXTREME_HILLS_WITH_TREES) || c == id(Biomes.EXTREME_HILLS_EDGE)) return ocean ? id(Biomes.STONE_BEACH) : c;
        if (biome != null && biome.isSnowyBiome()) return ocean && !isBiomeOceanic(c) ? id(Biomes.COLD_BEACH) : c;
        if (c == id(Biomes.MESA) || c == id(Biomes.MESA_ROCK)) return ocean || mesa(n) && mesa(e) && mesa(w) && mesa(s) ? c : id(Biomes.DESERT);
        if (!ocean || c == id(Biomes.OCEAN) || c == id(Biomes.DEEP_OCEAN) || c == id(Biomes.RIVER) || c == id(Biomes.SWAMPLAND)) return c;
        return id(Biomes.BEACH);
    }

    /** What a jungle may lie next to without an edge between them. */
    private static boolean jungles(int id) {
        Biome b = Biome.getBiome(id);
        return b != null && b.getBiomeClass() == BiomeJungle.class || id == id(Biomes.JUNGLE_EDGE) || id == id(Biomes.JUNGLE) || id == id(Biomes.JUNGLE_HILLS)
                || id == id(Biomes.FOREST) || id == id(Biomes.TAIGA) || isBiomeOceanic(id);
    }

    private static boolean mesa(int id) {
        return Biome.getBiome(id) instanceof BiomeMesa;
    }
}
