/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input.horizontal;

import ac.rook.core.simulation.branch.condition.Condition;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.input.Input;

// LocalPlayer.shouldStopRunSprinting, shouldStopSwimSprinting, before 1.21.5 LocalPlayer.aiStep
public final class Sprint {

    private static final double SPEED_MODIFIER = 0.3F; // LivingEntity.SPEED_MODIFIER_SPRINTING

    private final boolean stopsWhenSlow;
    private final boolean swimNeedsFood;
    private final boolean flightKeepsSprint;

    public Sprint(Protocol protocol) {
        this.stopsWhenSlow = protocol.isBefore(Release.V1_21_5);
        this.swimNeedsFood = protocol.isAtLeast(Release.V1_21_5);
        this.flightKeepsSprint = protocol.isAtLeast(Release.V1_21_9);
    }

    public boolean mayRun(Tick tick, Input keys, int conditions) {
        boolean swims = Condition.SWIMMING.in(conditions);
        boolean tooHungry = tick.sprint().enoughFood().isFalse();
        if (tick.effects().blindness().isTrue() || swimNeedsFood && tooHungry) {
            return false;
        }
        if (swims && (tick.previous().onGround() || keys.shift())) {
            return true;
        }
        boolean forward = keys.forwardImpulse() || tick.sprint().forwardWhileImmobile();
        if (!forward || tooHungry) {
            return false;
        }
        if (stopsWhenSlow && movingSlowly(conditions) && !tick.fluid().mayBeUnderWater()) {
            return false;
        }
        return swims || !stopsRun(tick, conditions);
    }

    // LocalPlayer.aiStep before 1.21.5 stops the sprint of a slow player and under water starts it again,
    // so one that still sprints has the speed modifier back
    public boolean restarts(int conditions) {
        return stopsWhenSlow && Condition.SPRINTING.in(conditions) && Condition.CROUCHING.in(conditions);
    }

    private static boolean movingSlowly(int conditions) {
        return Condition.CROUCHING.in(conditions) || Condition.USING_ITEM.in(conditions);
    }

    private boolean stopsRun(Tick tick, int conditions) {
        // LocalPlayer.aiStep looks at the sprint ahead of the jump that ends a flight
        boolean flew = flightKeepsSprint && tick.flight().stoppedFlying();
        boolean inShallowWater =
                !flew && Condition.IN_WATER.in(conditions) && !tick.fluid().mayBeUnderWater();
        boolean horizontalCollision = tick.sprint().stoppedByWall() && !Condition.LAUNCHES.in(conditions);
        return inShallowWater || horizontalCollision;
    }

    public static float speed(double movementSpeed, boolean sprintSpeed) {
        return (float) (sprintSpeed ? movementSpeed * (1.0 + SPEED_MODIFIER) : movementSpeed);
    }
}
