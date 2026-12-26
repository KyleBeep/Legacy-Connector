package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

/**
 * Desert temples, jungle temples and witch huts. The modern overworld has them already; mod dimensions that use this generator get none, a mod's own
 * generator that extends it gets its temples.
 */
public class MapGenScatteredFeature extends MapGenStructure {
    public MapGenScatteredFeature() {
    }

    /** With the generator's options (the modern structure has none: they are ignored). */
    public MapGenScatteredFeature(java.util.Map options) {
    }

    /** Witches spawn in swamp huts. */
    private final java.util.List<legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase.SpawnListEntry> scatteredFeatureSpawnList = new java.util.ArrayList<>();

    {
        MapGenNetherBridge.mcc$spawn(scatteredFeatureSpawnList, "Witch", 1, 1, 1);
    }

    public java.util.List getScatteredFeatureSpawnList() {
        return scatteredFeatureSpawnList;
    }

    /** Whether the position is inside a swamp hut of this generator (chunk providers spawn witches there). */
    public boolean func_143030_a(int x, int y, int z) {
        StructureStart start = func_143028_c(x, y, z);
        if (start == null || start.getComponents().isEmpty()) return false;
        return start.getComponents().get(0).getClass().getSimpleName().equals("SwampHut");
    }

    @Override
    public String getStructureName() {
        return "Temple";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int x, int z) {
        return false;
    }

    @Override
    protected StructureStart getStructureStart(int x, int z) {
        return getClass() == MapGenScatteredFeature.class ? null : new Start(this.worldObj, this.rand, x, z);
    }

    /** One temple by the biome of the chunk's middle, for a mod's own generator: a jungle temple, a witch hut in the swamp, else a desert temple. */
    public static class Start extends StructureStart {
        public Start() {
        }

        public Start(legacyconnector.v1_7_10.net.minecraft.world.World world, java.util.Random rand, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            var biome = world.getBiomeGenForCoords(chunkX * 16 + 8, chunkZ * 16 + 8);
            if (biome == legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase.jungle || biome == legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase.jungleHills) {
                this.components.add(new ComponentScatteredFeaturePieces.JunglePyramid(rand, chunkX * 16, chunkZ * 16));
            } else if (biome == legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase.swampland) {
                this.components.add(new ComponentScatteredFeaturePieces.SwampHut(rand, chunkX * 16, chunkZ * 16));
            } else {
                this.components.add(new ComponentScatteredFeaturePieces.DesertPyramid(rand, chunkX * 16, chunkZ * 16));
            }
            this.updateBoundingBox();
        }
    }
}
