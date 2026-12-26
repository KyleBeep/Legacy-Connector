package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class NoTargetTest {
    /** #151: a 1.16.5 mod's tick handler called getType() on the null a legacy mod had written. */
    @Test
    void nullBecomesAMissThatOldModsReadAsNull() {
        HitResult none = NoTarget.orMiss(null, null);
        assertEquals(HitResult.Type.MISS, none.getType());
        assertTrue(NoTarget.is(none));
    }

    @Test
    void aResultStaysItself() {
        HitResult hit = new BlockHitResult(Vec3.ZERO, Direction.UP, BlockPos.ZERO, false);
        assertSame(hit, NoTarget.orMiss(hit, null));
        assertFalse(NoTarget.is(hit));
        assertFalse(NoTarget.is(BlockHitResult.miss(Vec3.ZERO, Direction.UP, BlockPos.ZERO)));
        assertFalse(NoTarget.is(null));
    }
}
