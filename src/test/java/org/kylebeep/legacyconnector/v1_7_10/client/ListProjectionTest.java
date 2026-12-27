package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

/** The texture projection of a kept list (#316): the mesh stands in the list's own space, the caller's pose goes into the projection. */
class ListProjectionTest {
    private static Vector4f coordinates(LegacyFixedFunction.TexProj t, Vector4f uv, Vector4f at) {
        return new Matrix4f().set(t.m, 0).transform(new Vector4f(uv)).add(new Matrix4f().set(t.m, 16).transform(new Vector4f(at)));
    }

    @Test
    void theSameCoordinatesFromTheListsOwnSpace() {
        var a = new Matrix4f().translation(0.5F, 0.25F, 0);
        var b = new Matrix4f().perspective(1.2F, 1.7F, 0.05F, 200F).rotateX(0.3F);
        var pose = new Matrix4f().translation(3, -2, -9).rotateY(0.8F).scale(2);
        var written = new LegacyFixedFunction.TexProj(a, b);
        var uv = new Vector4f(0.2F, 0.7F, 0, 1);
        for (var corner : new Vector4f[] {new Vector4f(0, 0, 0, 1), new Vector4f(5, 1, -3, 1), new Vector4f(-4, 7, 2, 1)}) {
            var expected = coordinates(written, uv, pose.transform(new Vector4f(corner)));
            var kept = coordinates(written.under(pose), uv, corner);
            for (int i = 0; i < 4; i++) assertEquals(expected.get(i), kept.get(i), 1.0E-3F);
        }
    }

    /** A plain texture matrix (scale and shift) gives the program what the corners got when they were written out. */
    @Test
    void aMovedTextureIsTheSameFromAnyPlace() {
        var matrix = new Matrix4f().translation(0.3F, -0.6F, 0).scale(2, 0.5F, 1);
        var written = new LegacyFixedFunction.TexProj(matrix, new Matrix4f().zero());
        var uv = new Vector4f(0.2F, 0.7F, 0, 1);
        var expected = matrix.transform(new Vector4f(uv));
        var kept = coordinates(written.under(new Matrix4f().translation(3, -2, -9).rotateY(0.8F)), uv, new Vector4f(5, 1, -3, 1));
        for (int i = 0; i < 4; i++) assertEquals(expected.get(i), kept.get(i), 1.0E-5F);
        assertEquals(1.0F, kept.w, 1.0E-6F, "nothing to divide by");
    }

    @Test
    void anIdentityIsNoTextureMatrix() {
        assertNull(RenderContext.unlessIdentity(new Matrix4f()));
        assertNotNull(RenderContext.unlessIdentity(new Matrix4f().translation(0.5F, 0, 0)));
    }
}
