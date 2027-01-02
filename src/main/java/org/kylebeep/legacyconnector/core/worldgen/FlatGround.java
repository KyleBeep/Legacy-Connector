package org.kylebeep.legacyconnector.core.worldgen;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.FlatLevelSource;

/**
 * Where a flat world's ground is, as the old {@code WorldType.getMinimumSpawnHeight} says it: one above the top layer. 1.7.10 answered 4,
 * which is that of its own flat world (bottom 0, four layers); a modern flat world starts at -64, so its ground is at -61 and everything a mod
 * compared with "4 or higher" was far above it: The Lord of the Rings' villages placed no building on it.
 */
public final class FlatGround {
    private FlatGround() {}

    /**
     * Whether {@code level} is a view of a flat world that goes below y 0. The old generators see 0 as the bottom of the world while a chunk is made;
     * in such a world the ground itself is under it (y -61), so a search for the ground that ends at 0 never reaches it.
     */
    public static boolean belowZero(LevelAccessor level) {
        return level != null && level.getMinBuildHeight() < 0 && level instanceof ServerLevelAccessor server
                && server.getLevel().getChunkSource().getGenerator() instanceof FlatLevelSource;
    }

    /**
     * A height drawn between 0 and the top of a column ({@code rand.nextInt(chunk.getTopFilledSegment() + 15)}): on a flat world that goes below 0
     * counted from its bottom, so the draw stands on the ground as often as it did on the old flat world (bottom 0, ground y 3); else unchanged.
     */
    public static int liftDraw(int y, LevelAccessor level) {
        return belowZero(level) ? level.getMinBuildHeight() + y : y;
    }

    /** The modern y of the first free block of a flat world ({@code level} may be null: the old answer, 4). */
    public static int spawnHeight(LevelAccessor level) {
        if (level == null || level.getMinBuildHeight() >= 0) return 4;
        if (level instanceof ServerLevelAccessor server
                && server.getLevel().getChunkSource().getGenerator() instanceof FlatLevelSource flat) {
            return flat.getSpawnHeight(level);
        }
        return level.getMinBuildHeight() + 4; // a client level, or a mod's own flat dimension: the default four layers
    }
}
