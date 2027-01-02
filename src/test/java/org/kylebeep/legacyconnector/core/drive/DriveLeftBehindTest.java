package org.kylebeep.legacyconnector.core.drive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Test;

/** A block entity left behind is the layer's failure only when the block's removal is the game's default (or hosts an older game's). */
class DriveLeftBehindTest {
    private abstract static class OwnWay extends Block {
        OwnWay(Properties properties) {
            super(properties);
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {}
    }

    private abstract static class Plain extends Block {
        Plain(Properties properties) {
            super(properties);
        }
    }

    @Test
    void aBlockEntityOfAnotherBlockIsNotBlamedOnTheNextSubject() {
        org.kylebeep.legacyconnector.GameForTests.boot();
        var chest = new net.minecraft.world.level.block.entity.ChestBlockEntity(BlockPos.ZERO, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
        BlockState slab = net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState();
        assertEquals(chest.getBlockState(), DriveStage.madeFor(chest, slab));
        BlockState turned = net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.WATERLOGGED, true);
        assertEquals(turned, DriveStage.madeFor(chest, turned));
    }

    @Test
    void onlyARemovalOfItsOwnCounts() {
        assertNull(DriveStage.ownRemoval(Plain.class));
        assertEquals(ObserverBlock.class, DriveStage.ownRemoval(ObserverBlock.class));
        // a test class of the layer's own packages is a host: still reported
        assertNull(DriveStage.ownRemoval(OwnWay.class));
    }
}
