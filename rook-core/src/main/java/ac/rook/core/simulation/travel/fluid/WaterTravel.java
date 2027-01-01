/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel.fluid;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.branch.MoveResult;
import ac.rook.core.simulation.input.horizontal.MoveRelative;
import ac.rook.core.simulation.input.horizontal.Sprint;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.BlockSpeedFactor;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class WaterTravel {

    private static final float SPEED = 0.02F; // LivingEntity.travelInWater
    private static final float VERTICAL_DRAG = 0.8F; // LivingEntity.travelInWater before 26.4
    private static final float SPRINTING_SLOW_DOWN = 0.9F; // LivingEntity.travelInWater
    private static final float EFFICIENT_SLOW_DOWN = 0.54600006F; // LivingEntity.travelInWater
    private static final float AIR_EFFICIENCY = 0.5F; // LivingEntity.travelInWater
    private static final float DOLPHINS_GRACE_SLOW_DOWN = 0.96F; // LivingEntity.travelInWater

    private final MoveRelative moveRelative;
    private final BlockSpeedFactor speedFactor = new BlockSpeedFactor();
    private final FluidFall fluidFall = new FluidFall();
    private final boolean hasFluidDrag;

    public WaterTravel(Protocol protocol, Sine sine) {
        this.moveRelative = new MoveRelative(sine);
        this.hasFluidDrag = protocol.isAtLeast(Release.V26_4);
    }

    public void beforeMove(Tick tick, Branch branch) {
        float minEfficiency = efficiency(tick, branch.onGround(), false);
        float maxEfficiency = efficiency(tick, branch.onGround(), true);
        float minMovement = Sprint.speed(tick.attributes().movementSpeed().min(), branch.sprintSpeed());
        float maxMovement = Sprint.speed(tick.attributes().movementSpeed().max(), branch.sprintSpeed());
        float minSpeed = Math.min(speed(minEfficiency, minMovement), speed(maxEfficiency, minMovement));
        float maxSpeed = Math.max(speed(minEfficiency, maxMovement), speed(maxEfficiency, maxMovement));
        moveRelative.add(branch, tick.current().yaw(), minSpeed, maxSpeed);
    }

    private static float efficiency(Tick tick, boolean onGround, boolean max) {
        Span attribute = tick.attributes().waterMovementEfficiency();
        float efficiency = (float) (max ? attribute.max() : attribute.min());
        return onGround ? efficiency : efficiency * AIR_EFFICIENCY;
    }

    private static float speed(float efficiency, float movementSpeed) {
        return efficiency > 0.0F ? SPEED + (movementSpeed - SPEED) * efficiency : SPEED;
    }

    public void afterMove(Tick tick, MoveResult move, Area velocity) {
        speedFactor.apply(tick, move.fallFlying(), velocity);
        boolean onGround = move.onGround();
        TriState sprinting = move.sprinting();
        float minSlowDown = slowDown(tick, onGround, sprinting, false);
        float maxSlowDown = slowDown(tick, onGround, sprinting, true);
        velocity.x().multiply(minSlowDown, maxSlowDown);
        velocity.z().multiply(minSlowDown, maxSlowDown);
        velocity.y().multiply(hasFluidDrag ? tick.fluid().waterDrag() : VERTICAL_DRAG);
        fluidFall.apply(tick, sprinting, move.falling(), velocity.y());
    }

    private float slowDown(Tick tick, boolean onGround, TriState sprinting, boolean max) {
        TriState dolphinsGrace = tick.effects().dolphinsGrace();
        if (dolphinsGrace.isTrue()) {
            return DOLPHINS_GRACE_SLOW_DOWN;
        }
        float base = baseSlowDown(tick, sprinting, max);
        float efficiency = efficiency(tick, onGround, !max);
        float slowDown = efficiency > 0.0F ? base + (EFFICIENT_SLOW_DOWN - base) * efficiency : base;
        if (dolphinsGrace.isFalse()) {
            return slowDown;
        }
        return max ? Math.max(slowDown, DOLPHINS_GRACE_SLOW_DOWN) : Math.min(slowDown, DOLPHINS_GRACE_SLOW_DOWN);
    }

    private static float baseSlowDown(Tick tick, TriState sprinting, boolean max) {
        float walking = tick.fluid().waterSlowDown();
        if (sprinting.isTrue()) {
            return SPRINTING_SLOW_DOWN;
        }
        if (sprinting.isFalse()) {
            return walking;
        }
        return max ? Math.max(walking, SPRINTING_SLOW_DOWN) : Math.min(walking, SPRINTING_SLOW_DOWN);
    }
}
