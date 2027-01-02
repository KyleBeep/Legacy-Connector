package org.kylebeep.legacyconnector.core;

/**
 * {@code glRotate} about the axis (0, 0, 0), which GL does not define. A driver that computes its rotation matrix from the axis as given (an axis it cannot
 * normalize stays zero) gets {@code cos(angle) * identity + 0}: every direction scaled by the angle's cosine, which past 90 degrees is a point reflection.
 * AMD's driver and Mesa leave the matrix alone instead. Mods were drawn against the former: pages that stand a model upright with
 * {@code glRotatef(-135, 0, 0, 0)} (point reflected and 0.71 of the size) show it upside down when the call does nothing.
 *
 * <p>This rule is inferred from such a page's own layout; it was not measured on a driver. Where the cosine is next to zero (90 and 270 degrees) the formula
 * would flatten the model to nothing, and the matrix is left alone instead: nobody gains from a model that is not drawn.
 */
public final class ZeroAxisRotation {
    private ZeroAxisRotation() {
    }

    /** The factor on all three axes; 1 (no change) where the cosine would flatten the model. */
    public static float scale(double degrees) {
        double cos = Math.cos(Math.toRadians(degrees));
        return Math.abs(cos) < 0.01 ? 1.0F : (float) cos;
    }
}
