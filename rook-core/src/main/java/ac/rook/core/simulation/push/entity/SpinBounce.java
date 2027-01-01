/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.entity;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;

public final class SpinBounce {

    public static final double BOUNCE = -0.2; // LivingEntity.checkAutoSpinAttack, off a living entity it touches

    private static final double ATTACK_SLOWDOWN = 0.6; // Player.attack, in a sprint

    public void apply(Area velocity) {
        sideways(velocity.x());
        velocity.y().multiply(BOUNCE);
        sideways(velocity.z());
    }

    private static void sideways(Span axis) {
        axis.multiply(BOUNCE);
        double min = axis.min() * ATTACK_SLOWDOWN;
        double max = axis.max() * ATTACK_SLOWDOWN;
        axis.include(min).include(max);
    }
}
