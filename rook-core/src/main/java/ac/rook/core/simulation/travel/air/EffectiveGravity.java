/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel.air;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

public final class EffectiveGravity {

    private static final double SLOW_FALLING = 0.01; // LivingEntity.getEffectiveGravity

    private EffectiveGravity() {}

    public static double min(Tick tick, TriState falling) {
        double min = tick.attributes().gravity().min();
        boolean mayFallSlowly =
                falling.canBeTrue() && tick.effects().slowFalling().canBeTrue();
        return mayFallSlowly ? Math.min(min, SLOW_FALLING) : min;
    }

    public static double max(Tick tick, TriState falling) {
        double max = tick.attributes().gravity().max();
        boolean mayFallFully =
                falling.canBeFalse() || tick.effects().slowFalling().canBeFalse();
        return mayFallFully ? max : Math.min(max, SLOW_FALLING);
    }
}
