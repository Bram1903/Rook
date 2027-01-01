/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

import java.util.OptionalDouble;

public final class MeasuredSensitivity {

    private static final double MIN_CHANGE = 1.0E-3; // a pixel on the slider of the options, at a GUI scale of 7

    private volatile double value = Double.NaN;

    public OptionalDouble value() {
        double current = value;
        return Double.isNaN(current) ? OptionalDouble.empty() : OptionalDouble.of(current);
    }

    public boolean update(MouseSensitivity mouse) {
        if (!mouse.followed()) {
            return false;
        }
        double measured = mouse.sensitivity();
        if (Math.abs(measured - value) < MIN_CHANGE) {
            return false;
        }
        value = measured;
        return true;
    }
}
