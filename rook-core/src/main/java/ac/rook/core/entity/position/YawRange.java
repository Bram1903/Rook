/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.math.Degrees;
import lombok.Getter;

public final class YawRange {

    private float base;
    private double min;
    private double max;

    @Getter
    private boolean full = true;

    public void set(float yaw) {
        base = yaw;
        min = 0.0;
        max = 0.0;
        full = false;
    }

    public void unknown() {
        full = true;
    }

    public void set(YawRange other) {
        base = other.base;
        min = other.min;
        max = other.max;
        full = other.full;
    }

    public void rotateTo(float yaw) {
        if (full) {
            return;
        }
        double target = Degrees.wrap(yaw - base);
        double opposite = target >= 0.0 ? target - Degrees.HALF_CIRCLE : target + Degrees.HALF_CIRCLE;
        if (within(opposite)) {
            full = true;
            return;
        }
        double middle = (min + max) / 2.0;
        double reached = middle + Degrees.wrap(target - middle);
        min = Math.min(min, reached);
        max = Math.max(max, reached);
        full = max - min >= Degrees.FULL_CIRCLE;
    }

    private boolean within(double relative) {
        for (double rotated = relative - Degrees.FULL_CIRCLE;
                rotated <= relative + Degrees.FULL_CIRCLE;
                rotated += Degrees.FULL_CIRCLE) {
            if (rotated >= min && rotated <= max) {
                return true;
            }
        }
        return false;
    }

    public void include(YawRange other) {
        if (other.full) {
            unknown();
            return;
        }
        rotateTo((float) other.from());
        rotateTo((float) other.to());
    }

    public double distance(float yaw) {
        if (full) {
            return 0.0;
        }
        double middle = base + (min + max) / 2.0;
        return Math.max(0.0, Math.abs(Degrees.wrap(yaw - middle)) - (max - min) / 2.0);
    }

    public double from() {
        return base + min;
    }

    public double to() {
        return base + max;
    }
}
