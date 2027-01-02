package org.kylebeep.legacyconnector.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SecondViewClipsTest {
    private static float side(float[] plane, double x, double y, double z) {
        return (float) (plane[0] * x + plane[1] * y + plane[2] * z + plane[3]);
    }

    @Test
    void thePlaneLiesBehindThePortalBlock() {
        // a portal in block x=5 facing +x hangs on the wall block x=4: everything from x=5 on is kept
        float[] east = SecondViewClips.plane(5, 64, 0, 1, 0, 0);
        assertEquals(0.0F, side(east, 5.0, 64, 0));
        assertTrue(side(east, 5.5, 64, 0) > 0);
        assertTrue(side(east, 4.5, 64, 0) < 0);
        // facing -x it hangs on the wall block x=6: everything up to x=6 is kept
        float[] west = SecondViewClips.plane(5, 64, 0, -1, 0, 0);
        assertEquals(0.0F, side(west, 6.0, 64, 0));
        assertTrue(side(west, 5.5, 64, 0) > 0);
        assertTrue(side(west, 6.5, 64, 0) < 0);
        // on a floor
        float[] up = SecondViewClips.plane(0, 70, 0, 0, 1, 0);
        assertTrue(side(up, 0, 70.5, 0) > 0);
        assertTrue(side(up, 0, 69.5, 0) < 0);
    }
}
