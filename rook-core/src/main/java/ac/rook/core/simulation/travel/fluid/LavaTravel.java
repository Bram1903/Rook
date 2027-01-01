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
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.BlockSpeedFactor;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.fluid.Fluids;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class LavaTravel {

    private static final float SPEED = 0.02F; // LivingEntity.travelInLava
    private static final float DRAG = 0.5F; // LivingEntity.travelInLava before 26.4
    private static final float SHALLOW_VERTICAL_DRAG = 0.8F; // LivingEntity.travelInLava
    private static final double GRAVITY_DIVISOR = 4.0; // LivingEntity.travelInLava

    private final MoveRelative moveRelative;
    private final BlockSpeedFactor speedFactor = new BlockSpeedFactor();
    private final FluidFall fluidFall = new FluidFall();
    private final Span deepY = new Span();
    private final boolean measuredAfterMove;
    private final boolean hasFluidDrag;

    public LavaTravel(Protocol protocol, Sine sine) {
        this.moveRelative = new MoveRelative(sine);
        this.measuredAfterMove = Fluids.allMeasuredAfterMove(protocol);
        this.hasFluidDrag = protocol.isAtLeast(Release.V26_4);
    }

    public void beforeMove(Tick tick, Branch branch) {
        moveRelative.add(branch, tick.current().yaw(), SPEED, SPEED);
    }

    public void afterMove(Tick tick, MoveResult move, Area velocity) {
        speedFactor.apply(tick, move.fallFlying(), velocity);
        float drag = hasFluidDrag ? tick.fluid().lavaDrag() : DRAG;
        velocity.x().multiply(drag);
        velocity.z().multiply(drag);
        Span y = velocity.y();
        TriState deep = deep(tick);
        deepY.set(y).multiply(drag);
        if (deep.isTrue()) {
            y.set(deepY);
        } else {
            y.multiply(SHALLOW_VERTICAL_DRAG);
            fluidFall.apply(tick, move.sprinting(), move.falling(), y);
            if (deep.isUnknown()) {
                y.include(deepY);
            }
        }
        Span gravity = fluidFall.effectiveGravity(tick, move.falling());
        y.add(-gravity.max() / GRAVITY_DIVISOR, -gravity.min() / GRAVITY_DIVISOR);
    }

    // LivingEntity.isInShallowFluid
    private TriState deep(Tick tick) {
        Span threshold = tick.fluid().jumpThreshold();
        boolean measuresAgain = measuredAfterMove && tick.mover() != Mover.STRIDER; // Strider.checkFallDamage
        return measuresAgain
                ? tick.collision().lavaDeeperAfterMove(threshold)
                : tick.collision().fluidDeeperThan(threshold);
    }
}
