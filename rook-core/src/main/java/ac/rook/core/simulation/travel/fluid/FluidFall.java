/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel.fluid;

import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.air.EffectiveGravity;
import ac.rook.core.state.TriState;

final class FluidFall {

    private static final double GRAVITY_DIVISOR = 16.0; // LivingEntity.getFluidFallingAdjustedMovement
    private static final double NEAR = 0.003; // LivingEntity.getFluidFallingAdjustedMovement
    private static final double RESTING = 0.005; // LivingEntity.getFluidFallingAdjustedMovement
    private static final double HOVERING = -0.003; // LivingEntity.getFluidFallingAdjustedMovement

    private final Span gravity = new Span();

    void apply(Tick tick, TriState sprinting, TriState falling, Span y) {
        if (sprinting.isTrue()) {
            return;
        }
        Span gravity = effectiveGravity(tick, falling);
        double fromMin = y.min();
        double fromMax = y.max();
        boolean mayHover = falling.canBeTrue() && mayHover(fromMin, fromMax, gravity);
        y.set(fromMin - gravity.max() / GRAVITY_DIVISOR, fromMax - gravity.min() / GRAVITY_DIVISOR);
        if (sprinting.canBeTrue() || gravity.min() == 0.0) {
            y.include(fromMin).include(fromMax);
        }
        if (mayHover) {
            y.include(HOVERING);
        }
    }

    private static boolean mayHover(double fromMin, double fromMax, Span gravity) {
        double min = Math.max(fromMin, gravity.min() / GRAVITY_DIVISOR - NEAR);
        double max = Math.min(fromMax, gravity.max() / GRAVITY_DIVISOR + NEAR);
        if (min > max) {
            return false;
        }
        return min <= RESTING - NEAR || max >= RESTING + NEAR;
    }

    Span effectiveGravity(Tick tick, TriState falling) {
        return gravity.set(EffectiveGravity.min(tick, falling), EffectiveGravity.max(tick, falling));
    }
}
