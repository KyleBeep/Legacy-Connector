package org.kylebeep.legacyconnector.core;

/**
 * {@code glRotate} about the axis (0, 0, 0), which GL does not define. A driver that computes its rotation matrix from the axis as given (an axis it cannot
 * normalize stays zero) gets {@code cos(angle) * identity + 0}: every direction scaled by the angle's cosine, which past 90 degrees is a point reflection.
 * AMD's driver and Mesa leave the matrix alone instead. Mods were drawn against the former: pages that stand a model upright with
 * {@code glRotatef(-135, 0, 0, 0)} (point reflected and 0.71 of the size) show it upside down when the call does nothing.
 */
public final class ZeroAxisRotation {
    private ZeroAxisRotation() {
    }

    /** The factor on all three axes. */
    public static float scale(double degrees) {
        return (float) Math.cos(Math.toRadians(degrees));
    }
}
