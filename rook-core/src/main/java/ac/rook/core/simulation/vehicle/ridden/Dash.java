/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden;

import ac.rook.core.math.Span;

public final class Dash {

    private Dash() {}

    public static void along(Span axis, double direction, double min, double max) {
        double first = direction * min;
        double second = direction * max;
        axis.add(Math.min(first, second), Math.max(first, second));
    }
}
