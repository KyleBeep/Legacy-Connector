package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_7_10.net.minecraft.world.ChunkPosition;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderGenerate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1710.Broken1710;

/** The generator of a world that was loaded has made no chunk yet; the chunks read from disk tell it its strongholds and huts again. */
class AfterRestart1710Test {
    @BeforeAll
    static void game() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static Broken1710.Yard swamp() {
        return new Broken1710.Yard() {
            @Override
            public long getSeed() {
                return 42L;
            }

            @Override
            public Random setRandomSeed(int x, int z, int salt) {
                return new Random(x * 341873128712L + z * 132897987541L + getSeed() + salt);
            }

            @Override
            public BiomeGenBase getBiomeGenForCoords(int x, int z) {
                return BiomeGenBase.swampland;
            }

            @Override
            public WorldChunkManager getWorldChunkManager() {
                return new WorldChunkManager() {
                    @Override
                    public BiomeGenBase getBiomeGenAt(int x, int z) {
                        return BiomeGenBase.swampland;
                    }

                    @Override
                    public ChunkPosition findBiomePosition(int x, int z, int range, List biomes, Random random) {
                        return null;
                    }
                };
            }
        };
    }

    // the game's generators count as the overworld's in a world without a level, so these are a mod's
    private static class Holds extends MapGenStronghold {}

    private static class Huts extends MapGenScatteredFeature {}

    private static class NoShafts extends MapGenMineshaft {
        @Override
        public boolean canSpawnStructureAtCoords(int x, int z) {
            return false;
        }
    }

    private static class NoVillages extends MapGenVillage {
        @Override
        public boolean canSpawnStructureAtCoords(int x, int z) {
            return false;
        }
    }

    private static ChunkProviderGenerate generator(World world) {
        ChunkProviderGenerate made = new ChunkProviderGenerate(world, 42L, true);
        made.strongholdGenerator = new Holds();
        made.scatteredFeatureGenerator = new Huts();
        made.mineshaftGenerator = new NoShafts();
        made.villageGenerator = new NoVillages();
        return made;
    }

    /** A hut is set on the ground when it is built; a restart does not put it back to where it was laid out. */
    @Test
    void theSaveKeepsTheGroundOfAHut() {
        var storage = new legacyconnector.v1_7_10.net.minecraft.world.storage.MapStorage((net.minecraft.world.level.storage.DimensionDataStorage) null);
        World world = swamp();
        Huts before = new Huts();
        before.worldObj = world;
        before.mcc$load(world, storage);
        StructureStart start = before.getStructureStart(3, 5);
        var hut = (ComponentScatteredFeaturePieces.SwampHut) start.getComponents().get(0);
        hut.getBoundingBox().offset(0, 20, 0);
        start.updateBoundingBox();
        before.func_143026_a(3, 5, start);
        Huts after = new Huts();
        after.worldObj = world;
        after.mcc$load(world, storage);
        var box = hut.getBoundingBox();
        assertNotNull(after.func_143028_c(box.minX + 1, box.minY + 1, box.minZ + 1));
        assertNull(after.func_143028_c(box.minX + 1, box.minY - 10, box.minZ + 1));
    }

    @Test
    void aLoadedWorldKnowsItsStrongholdsAndHuts() {
        World world = swamp();
        Huts look = new Huts();
        look.worldObj = world;
        int[] hut = null;
        for (int x = 0; x < 32 && hut == null; x++) for (int z = 0; z < 32; z++) if (look.canSpawnStructureAtCoords(x, z)) hut = new int[] {x, z};
        assertNotNull(hut);
        ChunkProviderGenerate before = generator(world), after = generator(world);
        before.recreateStructures(hut[0], hut[1]);
        ChunkPosition known = before.strongholdGenerator.mcc$nearestKnown(0, 64, 0);
        assertNotNull(known);
        assertNull(after.strongholdGenerator.mcc$nearestKnown(0, 64, 0), "nothing was loaded yet");
        after.recreateStructures(hut[0] + 1, hut[1] - 1);
        ChunkPosition again = after.strongholdGenerator.mcc$nearestKnown(0, 64, 0);
        assertEquals(known.chunkPosX, again.chunkPosX);
        assertEquals(known.chunkPosZ, again.chunkPosZ);
        int x = hut[0] * 16 + 2, z = hut[1] * 16 + 2;
        assertSame(after.scatteredFeatureGenerator.getScatteredFeatureSpawnList(), after.getPossibleCreatures(EnumCreatureType.monster, x, 65, z));
        assertSame(BiomeGenBase.swampland.getSpawnableList(EnumCreatureType.monster), after.getPossibleCreatures(EnumCreatureType.monster, x, 90, z));
    }
}
