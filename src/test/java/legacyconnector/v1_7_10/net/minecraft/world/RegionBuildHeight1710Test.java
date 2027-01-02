package legacyconnector.v1_7_10.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;

/**
 * 1.7.10's setBlock did nothing above and below the world, in generation too. A write into the game's generation region left a pending block entity
 * there, made and warned about when the chunk was finished (#941: thousands of skulls at y=256 in a dimension 256 high).
 */
class RegionBuildHeight1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void aWriteAboveOrBelowAChunkBeingGeneratedIsRefused() throws ReflectiveOperationException {
        var region = GenRegionForTests.empty(); // 0 to 256
        assertFalse(World.mcc$pastTheRegion(region, new BlockPos(5, 255, 5)));
        var world = World.mcc$wrap(region);
        for (int y : new int[] {256, -1}) {
            assertFalse(world.setBlock(5, y, 5, legacyconnector.v1_7_10.net.minecraft.init.Blocks.chest, 0, 2), "y=" + y);
            assertNull(region.getChunk(0, 0).getBlockEntityNbt(new BlockPos(5, y, 5)), "no block entity noted at y=" + y);
        }
    }
}
