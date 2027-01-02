package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.decoration.PaintingVariant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.OldHangingTags1122;

/** Paintings and item frames of 1.12.2 tags face the way they did and hang where they did (#938). */
class OldHangingTags1122Test {
    /** 1.12.2's numbers: south, west, north, east. */
    private static final Direction[] OLD = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};

    @BeforeAll
    static void boot() {
        GameForTests.entities(); // makes a painting
    }

    @Test
    void eachFacingOfAnOldTag() {
        for (int i = 0; i < 4; i++) {
            var old = new CompoundTag();
            old.putByte("Facing", (byte) i);
            var painting = OldHangingTags1122.present(EntityType.PAINTING, old);
            assertEquals(OLD[i], Direction.from2DDataValue(painting.getByte("facing")));
            var frame = OldHangingTags1122.present(EntityType.ITEM_FRAME, old);
            assertEquals(OLD[i], Direction.from3DDataValue(frame.getByte("Facing")));
        }
    }

    @Test
    void aTagOfTodayStaysAsItIs() {
        var painting = new CompoundTag();
        painting.putByte("facing", (byte) 2);
        assertSame(painting, OldHangingTags1122.present(EntityType.PAINTING, painting));
        var frame = new CompoundTag();
        frame.putByte("Facing", (byte) Direction.UP.get3DDataValue());
        frame.putBoolean("Fixed", false);
        assertSame(frame, OldHangingTags1122.present(EntityType.ITEM_FRAME, frame));
    }

    /** 1.12.2 put a picture an even number of blocks wide or high half a block to the side (seen from the front: rotateYCCW) or up; today's must too. */
    @Test
    void eachSizeAndFacingHangsWhereItDid() throws Exception {
        var level = BlocksLevel.withTiles(Map.of(), false).withServer().withPaintingVariant();
        var at = new BlockPos(5, 64, 5);
        for (int[] size : new int[][] {{1, 1}, {2, 1}, {1, 2}, {2, 2}, {4, 2}, {4, 3}, {4, 4}}) {
            for (Direction facing : OLD) {
                var painting = new Painting(EntityType.PAINTING, level);
                painting.setVariant(Holder.direct(new PaintingVariant(size[0], size[1], ResourceLocation.withDefaultNamespace("kebab"))));
                painting.setPos(at.getX(), at.getY(), at.getZ());
                org.kylebeep.legacyconnector.v1_7_10.entity.ModernAccess.setHangingDirection(painting, facing);
                Direction side = facing.getCounterClockWise();
                double offW = size[0] % 2 == 0 ? 0.5 : 0, offH = size[1] % 2 == 0 ? 0.5 : 0;
                double x = at.getX() + 0.5 - facing.getStepX() * 0.46875 + offW * side.getStepX();
                double z = at.getZ() + 0.5 - facing.getStepZ() * 0.46875 + offW * side.getStepZ();
                var center = painting.getBoundingBox().getCenter();
                String what = size[0] + "x" + size[1] + " " + facing;
                assertEquals(x, center.x, 1e-9, what);
                assertEquals(at.getY() + 0.5 + offH, center.y, 1e-9, what);
                assertEquals(z, center.z, 1e-9, what);
            }
        }
    }
}
