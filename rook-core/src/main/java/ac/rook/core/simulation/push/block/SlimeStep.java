/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.block;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

public final class SlimeStep {

    private static final double MAX_STEP_SPEED = 0.1; // SlimeBlock.stepOn
    private static final double MIN_SCALE = 0.4; // SlimeBlock.stepOn
    private static final double FALL_SCALE = 0.2; // SlimeBlock.stepOn

    public void widen(Tick tick, TriState steppingCarefully, Area velocity) {
        TriState slime = tick.collision().ground().slime();
        if (!tick.current().onGround() || slime.isFalse() || steppingCarefully.isTrue()) {
            return;
        }
        Span y = velocity.y();
        double minFall = y.distanceTo(0.0);
        double maxFall = Math.max(Math.abs(y.min()), Math.abs(y.max()));
        if (minFall >= MAX_STEP_SPEED) {
            return;
        }
        double min = MIN_SCALE + minFall * FALL_SCALE;
        double max = MIN_SCALE + Math.min(maxFall, MAX_STEP_SPEED) * FALL_SCALE;
        boolean certain = slime.isTrue() && steppingCarefully.isFalse() && maxFall < MAX_STEP_SPEED;
        scale(velocity.x(), min, max, certain);
        scale(velocity.z(), min, max, certain);
    }

    private static void scale(Span axis, double min, double max, boolean certain) {
        double fromMin = axis.min();
        double fromMax = axis.max();
        axis.multiply(min, max);
        if (!certain) {
            axis.include(fromMin).include(fromMax);
        }
    }
}
