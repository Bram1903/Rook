/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

// SmoothDouble, which the smooth camera rotates by
final class SmoothCamera {

    private double behind;
    private double speed;

    double rotate(double rotation, double share) {
        behind += rotation;
        double next = (speed + behind) / 2.0;
        double rotated = (Math.abs(behind) > Math.signum(behind) * speed ? next : behind) * share;
        speed = next;
        behind -= rotated;
        return rotated;
    }
}
