/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.math;

public final class Degrees {
    public static final float FULL_CIRCLE = 360.0F;
    public static final float HALF_CIRCLE = 180.0F;
    private static final float RADIANS = (float) (Math.PI / 180.0); // Mth.DEG_TO_RAD

    private Degrees() {}

    public static float toRadians(float degrees) {
        return degrees * RADIANS;
    }

    // Mth.wrapDegrees
    public static float wrap(float degrees) {
        float wrapped = degrees % FULL_CIRCLE;
        if (wrapped >= HALF_CIRCLE) {
            wrapped -= FULL_CIRCLE;
        }
        return wrapped < -HALF_CIRCLE ? wrapped + FULL_CIRCLE : wrapped;
    }

    public static double wrap(double degrees) {
        double wrapped = degrees % FULL_CIRCLE;
        if (wrapped >= HALF_CIRCLE) {
            wrapped -= FULL_CIRCLE;
        }
        return wrapped < -HALF_CIRCLE ? wrapped + FULL_CIRCLE : wrapped;
    }
}
