package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which blend functions read glBlendColor, and so need legacy code's own: a 1.16.5 mod's white left there blackened a 1.7.10 glow (#151). */
class BlendConstantTest {
    @Test
    void onlyTheConstantFactorsReadIt() {
        for (int factor : new int[] {0x8001, 0x8002, 0x8003, 0x8004}) assertTrue(RenderContext.usesConstant(factor));
        for (int factor : new int[] {0, 1, 0x300, 770, 771, 0x308, 0x8005}) assertFalse(RenderContext.usesConstant(factor));
    }

    @Test
    void separateAlphaFactorsCount() {
        assertTrue(RenderContext.usesConstant(RenderContext.packBlend(1, 0x8002)));
        assertTrue(RenderContext.usesConstant(RenderContext.packBlend(0x8003, 0)));
        assertFalse(RenderContext.usesConstant(RenderContext.packBlend(770, 771)));
    }

    @Test
    void aFrameDoesNotLeaveItsConstantToTheNext() {
        float[] zero = new float[4], fade = {1, 1, 1, 0.5F};
        RenderContext.beginWorld(new com.mojang.blaze3d.vertex.PoseStack(), type -> null, 0, 0);
        RenderContext.mcc$blendConstant(1, 1, 1, 0.5F);
        RenderContext.beginWorld(new com.mojang.blaze3d.vertex.PoseStack(), type -> null, 0, 0);
        RenderContext.end();
        assertArrayEquals(fade, RenderContext.blendConstant(), "a nested frame ended, the outer one still has it");
        RenderContext.end();
        assertArrayEquals(zero, RenderContext.blendConstant());
    }
}
