package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class ZeroAxisRotationTest {
    @Test
    void theAnglesCosineOnAllThreeAxes() {
        assertEquals(1.0F, ZeroAxisRotation.scale(0), 1.0E-6F);
        assertEquals(-0.70710677F, ZeroAxisRotation.scale(-135), 1.0E-6F);
        assertEquals(-1.0F, ZeroAxisRotation.scale(180), 1.0E-6F);
    }

    @Test
    void aCosineThatWouldFlattenTheModelChangesNothing() {
        for (double degrees : new double[] {90, -90, 270, 450, 89.5}) assertEquals(1.0F, ZeroAxisRotation.scale(degrees), 0.0F, "at " + degrees);
        assertEquals((float) Math.cos(Math.toRadians(89)), ZeroAxisRotation.scale(89), 1.0E-6F);
    }

    /** The calls a 1.12.2 book makes to draw a living animal on a page (screen y grows downwards, z towards the reader). */
    private static Matrix4f page(float zeroAxisScale) {
        float rad = (float) (Math.PI / 180.0D);
        Vector3f axis = new Vector3f(0.0F, 1.0F, -0.1F).normalize();
        return new Matrix4f().scale(-90.0F, -90.0F, 90.0F).rotate(-90.0F * rad, 0.0F, 1.0F, 0.0F).scale(zeroAxisScale)
                .scale(1.0F / 3.6F, -1.0F / 3.6F, -1.0F / 3.6F).rotate(-45.0F * rad, axis.x, axis.y, axis.z)
                // the renderer: the body's yaw cancels the book's, then 1.12.2's model space (y down, the head towards -z)
                .rotate(180.0F * rad, 0.0F, 1.0F, 0.0F).scale(-1.0F, -1.0F, 1.0F);
    }

    @Test
    void theBooksAnimalStandsUprightAndFacesTheReader() {
        Matrix4f m = page(ZeroAxisRotation.scale(-135));
        Vector3f up = m.transformDirection(new Vector3f(0.0F, -1.0F, 0.0F));
        Vector3f front = m.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
        assertTrue(up.y < 0.0F, "head above feet: " + up);
        assertTrue(front.z > 0.0F, "front towards the reader: " + front);
        assertTrue(m.determinant3x3() < 0.0F, "not mirrored on a screen whose y grows downwards");
        // with the call doing nothing it is upside down and turned away
        Matrix4f nothing = page(1.0F);
        assertTrue(nothing.transformDirection(new Vector3f(0.0F, -1.0F, 0.0F)).y > 0.0F);
        assertTrue(nothing.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).z < 0.0F);
    }
}
