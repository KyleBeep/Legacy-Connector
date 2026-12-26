package legacyconnector.v1_7_10.net.minecraft.world.gen.layer;

import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;

/** Transitions between incompatible neighbours (hills edges, mesa rims, jungle edges, no swamp next to desert). */
public class GenLayerBiomeEdge extends GenLayerNeighbors {
    public GenLayerBiomeEdge(long seed, GenLayer parent) {
        super(seed, parent);
    }

    private static int id(BiomeGenBase b) {
        return b.biomeID;
    }

    /** A mountain edge appears only where the climates do not go together, not at every border. */
    private static boolean canBiomesBeNeighbors(int a, int b) {
        if (compareBiomesById(a, b)) return true;
        BiomeGenBase ba = biome(a);
        BiomeGenBase bb = biome(b);
        if (ba == null || bb == null) return false;
        BiomeGenBase.TempCategory ta = ba.getTempCategory();
        BiomeGenBase.TempCategory tb = bb.getTempCategory();
        return ta == tb || ta == BiomeGenBase.TempCategory.MEDIUM || tb == BiomeGenBase.TempCategory.MEDIUM;
    }

    private static boolean allSame(int c, int n, int e, int w, int s) {
        return compareBiomesById(n, c) && compareBiomesById(e, c) && compareBiomesById(w, c) && compareBiomesById(s, c);
    }

    private static boolean any(BiomeGenBase biome, int n, int e, int w, int s) {
        int b = id(biome);
        return n == b || e == b || w == b || s == b;
    }

    @Override
    int transform(int c, int n, int e, int w, int s, int nw, int ne, int sw, int se) {
        int hills = id(BiomeGenBase.extremeHills);
        if (compareBiomesById(c, hills)) {
            return canBiomesBeNeighbors(n, hills) && canBiomesBeNeighbors(e, hills) && canBiomesBeNeighbors(w, hills) && canBiomesBeNeighbors(s, hills) ? c
                    : id(BiomeGenBase.extremeHillsEdge);
        }
        if (c == id(BiomeGenBase.mesaPlateau_F) || c == id(BiomeGenBase.mesaPlateau)) return allSame(c, n, e, w, s) ? c : id(BiomeGenBase.mesa);
        if (c == id(BiomeGenBase.megaTaiga)) return allSame(c, n, e, w, s) ? c : id(BiomeGenBase.taiga);
        if (c == id(BiomeGenBase.desert)) return any(BiomeGenBase.icePlains, n, e, w, s) ? id(BiomeGenBase.extremeHillsPlus) : c;
        if (c == id(BiomeGenBase.swampland)) {
            if (any(BiomeGenBase.desert, n, e, w, s) || any(BiomeGenBase.coldTaiga, n, e, w, s) || any(BiomeGenBase.icePlains, n, e, w, s)) return id(BiomeGenBase.plains);
            if (any(BiomeGenBase.jungle, n, e, w, s)) return id(BiomeGenBase.jungleEdge);
        }
        return c;
    }
}
