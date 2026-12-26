package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's pumpkin patch: 64 tries on grass (the modern one makes 96). The pumpkins are the modern game's, which have no face yet. */
public class WorldGenPumpkin extends WorldGenerator {
    public WorldGenPumpkin() {
        super(false);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position) {
        var access = worldIn == null ? null : worldIn.mcc$access();
        if (access == null || position == null) return false;
        var center = position.mcc$modern();
        var pumpkin = net.minecraft.world.level.block.Blocks.PUMPKIN.defaultBlockState();
        for (int i = 0; i < 64; ++i) {
            var p = center.offset(rand.nextInt(8) - rand.nextInt(8), rand.nextInt(4) - rand.nextInt(4), rand.nextInt(8) - rand.nextInt(8));
            if (org.kylebeep.legacyconnector.core.worldgen.RegionChunks.outOfReach(access, p.getX(), p.getZ())) continue;
            if (access.isEmptyBlock(p) && access.getBlockState(p.below()).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) access.setBlock(p, pumpkin, 2);
        }
        return true;
    }
}
