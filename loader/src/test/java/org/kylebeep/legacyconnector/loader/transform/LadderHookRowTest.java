package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Forge's boolean isLivingOnLadder (up to 1.16.5) has a helper over the host's Optional one; without the row the call was a stand-in that threw every tick. */
class LadderHookRowTest {
    @Test
    void theBooleanShapeHasAHelper() {
        String calls = new String(ForwardStage.D_1201.read("mc-calls.tsv"), StandardCharsets.UTF_8);
        assertTrue(calls.contains("CommonHooks\tisLivingOnLadder\t(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;"
                + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;)Z\tApiCompat\tisLivingOnLadder\t-"));
    }
}
