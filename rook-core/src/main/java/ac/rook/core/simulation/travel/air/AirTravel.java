/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel.air;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.input.horizontal.MoveRelative;
import ac.rook.core.simulation.input.horizontal.Sprint;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.BlockSpeedFactor;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class AirTravel {

    public static final float AIR_DRAG = 0.91F; // LivingEntity.travelInAir
    public static final float VERTICAL_AIR_DRAG = 0.98F; // LivingEntity.travelInAir, getAirDrag
    private static final float GROUND_ACCELERATION = 0.21600002F; // LivingEntity.getFrictionInfluencedSpeed
    private static final double DEFAULT_FRICTION = 0.6; // LivingEntity.getFrictionInfluencedSpeed from 26.2

    private final MoveRelative moveRelative;
    private final BlockSpeedFactor speedFactor = new BlockSpeedFactor();
    private final FlyingSpeed flyingSpeed = new FlyingSpeed();
    private final Gravity gravity = new Gravity();
    private final boolean hasModifiers;

    public AirTravel(Protocol protocol, Sine sine) {
        this.moveRelative = new MoveRelative(sine);
        this.hasModifiers = protocol.isAtLeast(Release.V26_2);
    }

    public void beforeMove(Tick tick, Branch branch) {
        float yaw = tick.current().yaw();
        if (!branch.onGround()) {
            moveRelative.add(branch, yaw, flyingSpeed.min(tick, branch), flyingSpeed.max(tick, branch));
            return;
        }
        Span movementSpeed = tick.attributes().movementSpeed();
        Span friction = tick.collision().ground().friction(TriState.of(branch.slippery()));
        float minSpeed = groundSpeed(movementSpeed.min(), branch.sprintSpeed(), blockFriction(tick, friction, true));
        float maxSpeed = groundSpeed(movementSpeed.max(), branch.sprintSpeed(), blockFriction(tick, friction, false));
        moveRelative.add(branch, yaw, minSpeed, maxSpeed);
    }

    private float groundSpeed(double movementSpeed, boolean sprintSpeed, float blockFriction) {
        float speed = Sprint.speed(movementSpeed, sprintSpeed);
        if (hasModifiers && blockFriction <= DEFAULT_FRICTION) {
            return speed;
        }
        return speed * acceleration(blockFriction);
    }

    private float blockFriction(Tick tick, Span friction, boolean max) {
        float blockFriction = (float) (max ? friction.max() : friction.min());
        return hasModifiers ? modified(blockFriction, tick.attributes().frictionModifier(), max) : blockFriction;
    }

    public void afterMove(
            Tick tick, boolean onGround, TriState slippery, boolean flying, Span movementY, Area velocity) {
        if (!flying) {
            speedFactor.apply(tick, velocity);
        }
        Span friction = tick.collision().ground().friction(slippery);
        float minFriction = horizontalFriction(tick, onGround, friction, false);
        float maxFriction = horizontalFriction(tick, onGround, friction, true);
        velocity.x().multiply(minFriction, maxFriction);
        velocity.z().multiply(minFriction, maxFriction);
        gravity.apply(tick, velocity.y(), movementY);
        velocity.y().multiply(verticalDrag(tick, false), verticalDrag(tick, true));
    }

    private float horizontalFriction(Tick tick, boolean onGround, Span friction, boolean max) {
        float blockFriction = onGround ? blockFriction(tick, friction, max) : 1.0F;
        return blockFriction
                * (hasModifiers ? modified(AIR_DRAG, tick.attributes().airDragModifier(), max) : AIR_DRAG);
    }

    // LivingEntity.getFrictionInfluencedSpeed
    private static float acceleration(float blockFriction) {
        return GROUND_ACCELERATION / (blockFriction * blockFriction * blockFriction);
    }

    private float verticalDrag(Tick tick, boolean max) {
        return hasModifiers ? airDrag(tick, max) : VERTICAL_AIR_DRAG;
    }

    // LivingEntity.getAirDrag, AbstractBoat.getAirDrag
    public static float airDrag(Tick tick, boolean max) {
        return tick.mover().living()
                ? modified(VERTICAL_AIR_DRAG, tick.attributes().airDragModifier(), max)
                : 1.0F;
    }

    // LivingEntity.travelInAir from 26.2
    public static float modified(float friction, Span modifier, boolean max) {
        float applied = (float) (max ? modifier.min() : modifier.max());
        return Math.clamp(1.0F - (1.0F - friction) * applied, 0.0F, 1.0F);
    }
}
