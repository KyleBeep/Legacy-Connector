package org.kylebeep.legacyconnector.core.worldgen;

import java.util.function.IntUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The light of a chunk that is being generated. The modern game lights a chunk after its features and answers full daylight for it until then, in its
 * caves as well; a legacy chunk had its sky light from the moment its terrain stood (Chunk.generateSkylightMap, the same in 1.7.10 and 1.12.2), and
 * populators ask it: a mushroom wants less than 13, a flower 8 or open sky.
 */
public final class UnlitLight {
    private UnlitLight() {}

    /** The brighter of sky and block light at a position of a chunk being generated, without the night's darkening. */
    public static int at(LevelAccessor region, BlockPos p) {
        int sky = sky(region, p);
        return sky == 15 ? 15 : Math.max(sky, region.getBrightness(LightLayer.BLOCK, p));
    }

    /** The sky light of its column: none in a dimension without. */
    public static int sky(LevelAccessor region, BlockPos p) {
        if (!region.dimensionType().hasSkyLight()) return 0;
        int top = region.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ());
        if (p.getY() >= top) return 15;
        var at = new BlockPos.MutableBlockPos(p.getX(), 0, p.getZ());
        return column(p.getY(), top, y -> opacity(region, at.setY(y)));
    }

    /** Down the column from the first block that is in the light's way: each takes its opacity away, clear ones 1 from there on. */
    static int column(int y, int top, IntUnaryOperator opacity) {
        int light = 15;
        for (int at = top - 1; at >= y && light > 0; at--) {
            int taken = opacity.applyAsInt(at);
            light -= taken == 0 && light != 15 ? 1 : taken;
        }
        return Math.max(light, 0);
    }

    /** Water and ice took 3 from the light, now 1. */
    private static int opacity(LevelAccessor region, BlockPos p) {
        BlockState state = region.getBlockState(p);
        if (state.is(net.minecraft.world.level.block.Blocks.WATER) || state.is(net.minecraft.world.level.block.Blocks.ICE)
                || state.is(net.minecraft.world.level.block.Blocks.FROSTED_ICE)) return 3;
        return state.getLightBlock(region, p);
    }
}
