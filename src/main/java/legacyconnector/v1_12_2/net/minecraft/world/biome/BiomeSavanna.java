package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** 1.12.2 savanna: acacias, much grass, horses and donkeys, llamas on high ground. */
public class BiomeSavanna extends Biome {
    private static final legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenSavannaTree SAVANNA_TREE = new legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenSavannaTree(false);

    /** 1.8's {@code BiomeGenSavanna(int id)}. */
    public BiomeSavanna(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeSavanna(BiomeProperties properties) {
        super(properties);
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityHorse.class, 1, 2, 6));
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityDonkey.class, 1, 1, 1));
        if (getBaseHeight() > 1.1F) spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama.class, 8, 4, 4));
        decorator.treesPerChunk = 1;
        decorator.flowersPerChunk = 4;
        decorator.grassPerChunk = 20;
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return rand.nextInt(5) > 0 ? SAVANNA_TREE : TREE_FEATURE;
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        DOUBLE_PLANT_GENERATOR.setPlantType(legacyconnector.v1_12_2.net.minecraft.block.BlockDoublePlant.EnumPlantType.GRASS);
        if (TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), DecorateBiomeEvent.Decorate.EventType.GRASS)) {
            for (int i = 0; i < 7; ++i) {
                int x = rand.nextInt(16) + 8;
                int z = rand.nextInt(16) + 8;
                int y = rand.nextInt(worldIn.getHeight(pos.add(x, 0, z)).getY() + 32);
                DOUBLE_PLANT_GENERATOR.generate(worldIn, rand, pos.add(x, y, z));
            }
        }
        super.decorate(worldIn, rand, pos);
    }

    /** One class for all its kinds, also a mod's own: the biome edges compare it. */
    @Override
    public Class<? extends Biome> getBiomeClass() {
        return BiomeSavanna.class;
    }
}
