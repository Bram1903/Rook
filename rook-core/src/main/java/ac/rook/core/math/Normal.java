/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.math;

// Vec3.normalize
public final class Normal {

    private static final double MIN_LENGTH = 1.0E-5F;

    private Normal() {}

    public static double of(double coordinate, double length) {
        return length < MIN_LENGTH ? 0.0 : coordinate / length;
    }
}
