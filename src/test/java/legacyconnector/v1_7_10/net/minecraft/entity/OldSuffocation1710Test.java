package legacyconnector.v1_7_10.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10's suffocation test, for a wide and low mob standing on the ground (four blocks wide, one high). */
class OldSuffocation1710Test {
    @BeforeAll
    static void game() {
        GameForTests.entities();
    }

    /** Ground under the mob, up to y = 64. */
    private static Map<BlockPos, BlockState> ground() {
        var blocks = new HashMap<BlockPos, BlockState>();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) blocks.put(new BlockPos(x, 63, z), Blocks.STONE.defaultBlockState());
        }
        return blocks;
    }

    private static boolean inWall(Map<BlockPos, BlockState> blocks, float eyeHeight) throws ReflectiveOperationException {
        return Entity.mcc$oldInWall(BlocksLevel.of(blocks), 0.5, 64, 0.5, 4F, eyeHeight);
    }

    @Test
    void itsOwnEyesAreAboveTheGround() throws ReflectiveOperationException {
        assertFalse(inWall(ground(), 0.85F));
        assertFalse(inWall(ground(), 0.5F)); // a mod that asks half a block above eyes at its feet
    }

    @Test
    void eyesAtItsFeetReachTheGroundAsInTheOldGame() throws ReflectiveOperationException {
        assertTrue(inWall(ground(), 0F));
    }

    @Test
    void aBlockAtOneOfTheEightPointsSuffocates() throws ReflectiveOperationException {
        var blocks = ground();
        blocks.put(new BlockPos(2, 64, 2), Blocks.STONE.defaultBlockState()); // 0.5 + 0.4 * 4 = 2.1
        assertTrue(inWall(blocks, 0.85F));
    }

    @Test
    void aBlockBetweenThePointsDoesNot() throws ReflectiveOperationException {
        var blocks = ground();
        blocks.put(new BlockPos(0, 64, 0), Blocks.STONE.defaultBlockState());
        blocks.put(new BlockPos(1, 64, 1), Blocks.STONE.defaultBlockState());
        assertFalse(inWall(blocks, 0.85F));
    }
}
