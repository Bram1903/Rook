/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel.air;

import ac.rook.core.math.Area;
import ac.rook.core.math.Degrees;
import ac.rook.core.math.Span;
import ac.rook.core.math.ViewVector;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.rotation.Sine;

public final class FallFlyingTravel {

    private static final double LIFT = 0.75; // LivingEntity.updateFallFlyingMovement
    private static final double FALL_TO_FORWARD = -0.1; // LivingEntity.updateFallFlyingMovement
    private static final double CLIMB_FACTOR = 0.04; // LivingEntity.updateFallFlyingMovement
    private static final double CLIMB_LIFT = 3.2; // LivingEntity.updateFallFlyingMovement
    private static final double LOOK_PULL = 0.1; // LivingEntity.updateFallFlyingMovement
    private static final float HORIZONTAL_DRAG = 0.99F; // LivingEntity.updateFallFlyingMovement
    private static final float VERTICAL_DRAG = 0.98F; // LivingEntity.updateFallFlyingMovement

    private final Sine sine;
    private final ViewVector look;

    public FallFlyingTravel(Sine sine) {
        this.sine = sine;
        this.look = new ViewVector(sine);
    }

    public void beforeMove(Tick tick, Branch branch) {
        Area movement = branch.movement();
        look.calculate(tick.current().pitch(), tick.current().yaw());
        float leanAngle = Degrees.toRadians(tick.current().pitch());
        double lookHorizontal = Math.sqrt(look.x() * look.x() + look.z() * look.z());
        double minSpeed = minHorizontal(movement);
        double maxSpeed = maxHorizontal(movement);
        double leanCosine = Math.cos(leanAngle);
        double liftForce = leanCosine * leanCosine;
        fall(tick, movement.y(), liftForce);
        if (lookHorizontal > 0.0) {
            fallForward(movement, liftForce, lookHorizontal);
            if (leanAngle < 0.0F) {
                climb(movement, -sine.sin(leanAngle), minSpeed, maxSpeed, lookHorizontal);
            }
            pullToLook(movement.x(), look.x() / lookHorizontal, minSpeed, maxSpeed);
            pullToLook(movement.z(), look.z() / lookHorizontal, minSpeed, maxSpeed);
        }
        movement.x().multiply(HORIZONTAL_DRAG);
        movement.y().multiply(VERTICAL_DRAG);
        movement.z().multiply(HORIZONTAL_DRAG);
    }

    private static double minHorizontal(Area movement) {
        double x = movement.x().distanceTo(0.0);
        double z = movement.z().distanceTo(0.0);
        return Math.sqrt(x * x + z * z);
    }

    private static double maxHorizontal(Area movement) {
        double x = Math.max(Math.abs(movement.x().min()), Math.abs(movement.x().max()));
        double z = Math.max(Math.abs(movement.z().min()), Math.abs(movement.z().max()));
        return Math.sqrt(x * x + z * z);
    }

    private static void fall(Tick tick, Span y, double liftForce) {
        TriState falling = y.min() <= 0.0 && y.max() > 0.0 ? TriState.UNKNOWN : TriState.of(y.max() <= 0.0);
        double lift = -1.0 + liftForce * LIFT;
        y.add(EffectiveGravity.max(tick, falling) * lift, EffectiveGravity.min(tick, falling) * lift);
    }

    private void fallForward(Area movement, double liftForce, double lookHorizontal) {
        Span y = movement.y();
        double fromMin = Math.min(y.min(), 0.0) * FALL_TO_FORWARD * liftForce;
        double fromMax = Math.min(y.max(), 0.0) * FALL_TO_FORWARD * liftForce;
        add(movement.x(), look.x() * fromMin / lookHorizontal, look.x() * fromMax / lookHorizontal);
        add(movement.z(), look.z() * fromMin / lookHorizontal, look.z() * fromMax / lookHorizontal);
        y.set(y.min() + fromMin, y.max() + fromMax);
    }

    private void climb(Area movement, float upward, double minSpeed, double maxSpeed, double lookHorizontal) {
        double min = minSpeed * upward * CLIMB_FACTOR;
        double max = maxSpeed * upward * CLIMB_FACTOR;
        add(movement.x(), -look.x() * min / lookHorizontal, -look.x() * max / lookHorizontal);
        add(movement.z(), -look.z() * min / lookHorizontal, -look.z() * max / lookHorizontal);
        movement.y().add(min * CLIMB_LIFT, max * CLIMB_LIFT);
    }

    private static void pullToLook(Span axis, double direction, double minSpeed, double maxSpeed) {
        double minTarget = direction * (direction < 0.0 ? maxSpeed : minSpeed);
        double maxTarget = direction * (direction < 0.0 ? minSpeed : maxSpeed);
        axis.set(axis.min() + (minTarget - axis.min()) * LOOK_PULL, axis.max() + (maxTarget - axis.max()) * LOOK_PULL);
    }

    private static void add(Span axis, double first, double second) {
        axis.add(Math.min(first, second), Math.max(first, second));
    }
}
