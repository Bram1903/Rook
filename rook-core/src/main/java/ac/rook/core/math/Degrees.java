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
    private static final float MAX_ROUNDED = 1.0E7F; // a float still holds every degree

    private Degrees() {}

    public static float toRadians(float degrees) {
        return degrees * RADIANS;
    }

    // what a float loses at this rotation
    public static float rounding(float degrees) {
        return Math.ulp(Math.min(MAX_ROUNDED, Math.abs(degrees)));
    }

    // Mth.wrapDegrees, and Entity.setYRot discards what is not finite
    public static float wrap(float degrees) {
        if (!Float.isFinite(degrees)) {
            return 0.0F;
        }
        float wrapped = degrees % FULL_CIRCLE;
        if (wrapped >= HALF_CIRCLE) {
            wrapped -= FULL_CIRCLE;
        }
        return wrapped < -HALF_CIRCLE ? wrapped + FULL_CIRCLE : wrapped;
    }

    public static double wrap(double degrees) {
        if (!Double.isFinite(degrees)) {
            return 0.0;
        }
        double wrapped = degrees % FULL_CIRCLE;
        if (wrapped >= HALF_CIRCLE) {
            wrapped -= FULL_CIRCLE;
        }
        return wrapped < -HALF_CIRCLE ? wrapped + FULL_CIRCLE : wrapped;
    }
}
