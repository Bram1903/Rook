/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

final class FloatWhileRidden {

    static final float FLOAT_SPEED = 0.04F; // LivingEntity.floatInWaterWhileRidden

    void apply(Tick tick, TriState inWater, Area velocity) {
        TriState floats = inWater.isFalse() ? TriState.FALSE : inWater.and(floats(tick));
        if (floats.isTrue()) {
            velocity.y().add(FLOAT_SPEED, FLOAT_SPEED);
        } else if (floats.isUnknown()) {
            velocity.y().add(0.0, FLOAT_SPEED);
        }
    }

    private static TriState floats(Tick tick) {
        return tick.vehicle().ridden().floats().and(deepEnough(tick));
    }

    private static TriState deepEnough(Tick tick) {
        Span height = tick.collision().water().height();
        Span threshold = tick.fluid().jumpThreshold();
        if (height.min() > threshold.max()) {
            return TriState.TRUE;
        }
        return height.max() > threshold.min() ? TriState.UNKNOWN : TriState.FALSE;
    }
}
