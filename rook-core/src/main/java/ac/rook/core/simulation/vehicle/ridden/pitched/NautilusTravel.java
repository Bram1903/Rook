/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden.pitched;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.branch.MoveResult;
import ac.rook.core.simulation.input.horizontal.MoveRelative;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.BlockSpeedFactor;
import ac.rook.core.simulation.travel.Travel;
import ac.rook.protocol.geometry.rotation.Sine;

public final class NautilusTravel implements Travel {

    private static final float SPEED_IN_WATER = 0.0325F; // AbstractNautilus.getRiddenSpeed
    private static final double DRAG_IN_WATER = 0.9; // AbstractNautilus.travelInWater

    private final Travel outOfWater;
    private final MoveRelative moveRelative;
    private final BlockSpeedFactor speedFactor = new BlockSpeedFactor();
    private final Area inWater = new Area();

    public NautilusTravel(Sine sine, Travel outOfWater) {
        this.outOfWater = outOfWater;
        this.moveRelative = new MoveRelative(sine);
    }

    @Override
    public void beforeMove(Tick tick, Branch branch) {
        if (!branch.inWater()) {
            outOfWater.beforeMove(tick, branch);
            return;
        }
        Span attribute = tick.vehicle().ridden().speedAttribute();
        float minSpeed = SPEED_IN_WATER * (float) attribute.min();
        float maxSpeed = SPEED_IN_WATER * (float) attribute.max();
        moveRelative.add(branch, tick.current().yaw(), minSpeed, maxSpeed);
    }

    @Override
    public boolean afterMove(Tick tick, MoveResult move, Area into) {
        if (move.inWater().isTrue()) {
            slow(tick, into.set(move.motion()));
            return true;
        }
        if (!outOfWater.afterMove(tick, move, into)) {
            return false;
        }
        if (move.inWater().canBeTrue()) {
            into.include(slow(tick, inWater.set(move.motion())));
        }
        return true;
    }

    private Area slow(Tick tick, Area velocity) {
        speedFactor.apply(tick, velocity);
        velocity.x().multiply(DRAG_IN_WATER);
        velocity.y().multiply(DRAG_IN_WATER);
        velocity.z().multiply(DRAG_IN_WATER);
        return velocity;
    }

    @Override
    public boolean jumpsOutOfFluid(Tick tick, MoveResult move, Area velocity, Area into) {
        return !move.inWater().isTrue() && outOfWater.jumpsOutOfFluid(tick, move, velocity, into);
    }

    public double maxSpeed(Tick tick) {
        return SPEED_IN_WATER * (float) tick.vehicle().ridden().speedAttribute().max();
    }
}
