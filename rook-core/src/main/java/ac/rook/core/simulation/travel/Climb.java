/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

public final class Climb {

    private static final float MAX_SIDEWAYS = 0.15F; // LivingEntity.handleOnClimbable
    private static final float MIN_VERTICAL = -0.15F; // LivingEntity.handleOnClimbable
    // LivingEntity.handleRelativeFrictionAndCalculateMovement, travelInWater
    public static final double CLIMB_SPEED = 0.2;

    private final Area clamped = new Area();

    public void handleOnClimbable(Tick tick, Branch branch) {
        TriState climbable = tick.collision().climbable().before();
        if (climbable.isFalse() || branch.flying()) {
            return;
        }
        Area movement = branch.movement();
        clamped.set(movement);
        clampSideways(clamped.x());
        clampSideways(clamped.z());
        Span y = clamped.y();
        y.set(Math.max(y.min(), MIN_VERTICAL), Math.max(y.max(), MIN_VERTICAL));
        boolean suppressesSliding = !tick.mover().vehicle() && branch.keys().shift();
        if (suppressesSliding) {
            holdOn(tick.collision().climbable().scaffolding(), y);
        }
        if (climbable.isTrue()) {
            movement.set(clamped);
        } else {
            movement.include(clamped);
        }
    }

    private static void clampSideways(Span axis) {
        axis.set(
                Math.clamp(axis.min(), -MAX_SIDEWAYS, MAX_SIDEWAYS),
                Math.clamp(axis.max(), -MAX_SIDEWAYS, MAX_SIDEWAYS));
    }

    private static void holdOn(TriState inScaffolding, Span y) {
        if (inScaffolding.isTrue() || y.min() >= 0.0) {
            return;
        }
        if (inScaffolding.isFalse()) {
            y.set(0.0, Math.max(y.max(), 0.0));
        } else {
            y.include(0.0);
        }
    }

    public void climbUp(Tick tick, boolean inWater, TriState wall, TriState jumping, Area velocity) {
        TriState climbable = tick.collision().climbable().after();
        TriState climbs = inWater
                ? climbable.and(wall)
                : climbable.or(tick.collision().climbable().powderSnow()).and(wall.or(jumping));
        if (climbs.isTrue()) {
            velocity.y().set(CLIMB_SPEED);
        } else if (climbs.isUnknown()) {
            velocity.y().include(CLIMB_SPEED);
        }
    }
}
