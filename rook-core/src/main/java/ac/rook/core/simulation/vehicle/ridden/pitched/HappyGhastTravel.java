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
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class HappyGhastTravel implements Travel {

    private static final float JUMP_INPUT = 0.5F; // HappyGhast.getRiddenInput
    private static final float FLYING_SPEED_FACTOR = 3.9F; // HappyGhast.getRiddenInput
    private static final float AIR_DRAG = 0.91F; // LivingEntity.travelFlying
    private static final float WATER_DRAG = 0.8F; // LivingEntity.travelFlying before 26.4
    private static final double LAVA_DRAG = 0.5; // LivingEntity.travelFlying before 26.4

    private final BlockSpeedFactor speedFactor = new BlockSpeedFactor();
    private final PitchedInput pitchedInput;
    private final MoveRelative moveRelative;
    private final boolean hasFluidDrag;
    private final Span drag = new Span();

    public HappyGhastTravel(Protocol protocol, Sine sine) {
        this.pitchedInput = new PitchedInput(sine);
        this.moveRelative = new MoveRelative(sine);
        this.hasFluidDrag = protocol.isAtLeast(Release.V26_4);
    }

    @Override
    public void beforeMove(Tick tick, Branch branch) {
        pitchedInput.apply(tick, branch, branch.keys().jump() ? JUMP_INPUT : 0.0F);
        Span flyingSpeed = tick.vehicle().ridden().speedAttribute();
        Span speed = tick.attributes().movementSpeed();
        moveRelative.add(
                branch,
                FLYING_SPEED_FACTOR * flyingSpeed.min(),
                FLYING_SPEED_FACTOR * flyingSpeed.max(),
                tick.current().yaw(),
                (float) speed.min(),
                (float) speed.max());
    }

    @Override
    public boolean afterMove(Tick tick, MoveResult move, Area into) {
        TriState inWater = move.inWater();
        TriState inLava = move.inLava();
        drag.clear();
        if (inWater.canBeTrue()) {
            drag.include(hasFluidDrag ? tick.fluid().waterDrag() : WATER_DRAG);
        }
        if (inLava.canBeTrue()) {
            drag.include(hasFluidDrag ? tick.fluid().lavaDrag() : LAVA_DRAG);
        }
        if (inWater.or(inLava).canBeFalse()) {
            drag.include(AIR_DRAG);
        }
        speedFactor.apply(tick, into.set(move.motion()));
        into.x().multiply(drag.min(), drag.max());
        into.y().multiply(drag.min(), drag.max());
        into.z().multiply(drag.min(), drag.max());
        return true;
    }

    @Override
    public boolean jumpsOutOfFluid(Tick tick, MoveResult move, Area velocity, Area into) {
        return false;
    }
}
