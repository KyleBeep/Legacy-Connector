package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import com.mojang.blaze3d.vertex.VertexSorting;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.jupiter.api.Test;

/** One buffer for all of a renderer's draws: only a part whose type sorts its quads changes their order, and only in itself. */
class DrawRunTest {
    private static final int SIZE = 16, POSITION = 4;

    /** Quads facing the viewer at these distances. */
    private static ByteBuffer quads(float... distances) {
        ByteBuffer out = ByteBuffer.allocate(distances.length * 4 * SIZE).order(ByteOrder.nativeOrder());
        for (int i = 0; i < distances.length * 4; i++) {
            int corner = i & 3;
            out.putFloat(i * SIZE + POSITION, corner == 1 || corner == 2 ? 1 : -1);
            out.putFloat(i * SIZE + POSITION + 4, corner > 1 ? 1 : -1);
            out.putFloat(i * SIZE + POSITION + 8, -distances[i / 4]);
        }
        return out;
    }

    @Test
    void aSortedPartIsSortedInItself() {
        ByteBuffer vertices = quads(1, 2, 3, 1, 2, 3, 5, 9);
        int[] start = {0, 12, 24, 32};
        // far ones first, as the game draws them
        assertArrayEquals(new int[] {0, 1, 2, 5, 4, 3, 6, 7},
                DrawRun.order(vertices, SIZE, POSITION, start, new boolean[] {false, true, false}, VertexSorting.DISTANCE_TO_ORIGIN));
        assertArrayEquals(new int[] {0, 1, 2, 3, 4, 5, 7, 6},
                DrawRun.order(vertices, SIZE, POSITION, start, new boolean[] {false, false, true}, VertexSorting.DISTANCE_TO_ORIGIN));
        assertArrayEquals(new int[] {0, 1, 2, 3, 4, 5, 6, 7},
                DrawRun.order(vertices, SIZE, POSITION, start, new boolean[3], VertexSorting.DISTANCE_TO_ORIGIN));
    }
}
