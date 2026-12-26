package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** 1.12.2 snowy biome (ice plains, ice spikes when {@code superIcy}). */
public class BiomeSnow extends Biome {
    private final boolean superIcy;

    /** 1.8's {@code BiomeGenSnow(int id, boolean superIcy)}. */
    public BiomeSnow(int id, boolean superIcyIn) {
        this(superIcyIn, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeSnow(boolean superIcyIn, BiomeProperties properties) {
        super(properties);
        this.superIcy = superIcyIn;
        if (superIcyIn) topBlock = legacyconnector.v1_12_2.net.minecraft.init.Blocks.SNOW.getDefaultState();
        spawnableCreatureList.clear();
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit.class, 10, 2, 3));
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityPolarBear.class, 1, 1, 2));
        spawnableMonsterList.removeIf(e -> e.entityClass == legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySkeleton.class);
        spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySkeleton.class, 20, 4, 4));
        spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityStray.class, 80, 4, 4));
    }

    @Override
    public float getSpawningChance() {
        return 0.07F;
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return new legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenTaiga2(false);
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        if (superIcy && TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), DecorateBiomeEvent.Decorate.EventType.ICE)) {
            var spike = new legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenIceSpike();
            for (int i = 0; i < 3; ++i) {
                int x = rand.nextInt(16) + 8;
                int z = rand.nextInt(16) + 8;
                spike.generate(worldIn, rand, worldIn.getHeight(pos.add(x, 0, z)));
            }
            var path = new legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenIcePath(4);
            for (int i = 0; i < 2; ++i) {
                int x = rand.nextInt(16) + 8;
                int z = rand.nextInt(16) + 8;
                path.generate(worldIn, rand, worldIn.getHeight(pos.add(x, 0, z)));
            }
        }
        super.decorate(worldIn, rand, pos);
    }

    public boolean mcc$isSuperIcy() {
        return superIcy;
    }
}
