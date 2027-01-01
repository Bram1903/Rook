/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.branch.MoveResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.simulation.travel.air.FallFlyingTravel;
import ac.rook.core.simulation.travel.fluid.JumpOutOfFluid;
import ac.rook.core.simulation.travel.fluid.LavaTravel;
import ac.rook.core.simulation.travel.fluid.SwimPitch;
import ac.rook.core.simulation.travel.fluid.WaterTravel;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;

public final class PlayerTravel implements Travel {

    private static final double FLYING_VERTICAL_DRAG = 0.6; // Player.travel, while abilities.flying

    private final SwimPitch swimPitch;
    private final Climb climb = new Climb();
    private final AirTravel air;
    private final FallFlyingTravel fallFlying;
    private final WaterTravel water;
    private final LavaTravel lava;
    private final JumpOutOfFluid jumpOutOfFluid;
    private final Area other = new Area();
    private boolean written;

    public PlayerTravel(Protocol protocol, Sine sine) {
        this.swimPitch = new SwimPitch(sine);
        this.air = new AirTravel(protocol, sine);
        this.fallFlying = new FallFlyingTravel(sine);
        this.water = new WaterTravel(protocol, sine);
        this.lava = new LavaTravel(protocol, sine);
        this.jumpOutOfFluid = new JumpOutOfFluid(protocol);
    }

    @Override
    public void beforeMove(Tick tick, Branch branch) {
        swimPitch.apply(tick, branch);
        if (branch.inWater()) {
            water.beforeMove(tick, branch);
        } else if (branch.inLava()) {
            lava.beforeMove(tick, branch);
        } else if (branch.fallFlying()) {
            branch.yBeforeGlide().set(branch.movement().y());
            fallFlying.beforeMove(tick, branch);
        } else {
            air.beforeMove(tick, branch);
            climb.handleOnClimbable(tick, branch);
        }
    }

    @Override
    public boolean afterMove(Tick tick, MoveResult move, Area into) {
        if (move.flying().canBeTrue() && move.mayHitCeiling()) {
            return false;
        }
        written = false;
        if (move.inWater().canBeTrue()) {
            Area inWater = next(move, into);
            climb.climbUp(tick, true, move.horizontalCollision(), move.jumping(), inWater);
            water.afterMove(tick, move, inWater);
            merge(inWater, into);
        }
        if (move.inLava().canBeTrue()) {
            Area inLava = next(move, into);
            lava.afterMove(tick, move, inLava);
            merge(inLava, into);
        }
        if (move.inWater().or(move.inLava()).canBeFalse()) {
            travelInAir(tick, move, into);
        }
        if (move.flying().isTrue()) {
            into.y().set(move.yBeforeTravel()).multiply(FLYING_VERTICAL_DRAG);
        }
        return true;
    }

    private void travelInAir(Tick tick, MoveResult move, Area into) {
        if (move.fallFlying().canBeTrue()) {
            merge(next(move, into), into);
        }
        if (move.fallFlying().isTrue()) {
            return;
        }
        if (move.flying().canBeFalse()) {
            Area walked = next(move, into);
            climb.climbUp(tick, false, move.horizontalCollision(), move.jumping(), walked);
            air.afterMove(
                    tick, move.onGround(), move.slippery(), false, move.motion().y(), walked);
            merge(walked, into);
        }
        if (move.flying().canBeTrue()) {
            Area flown = next(move, into);
            air.afterMove(
                    tick, move.onGround(), move.slippery(), true, move.motion().y(), flown);
            flown.y().set(move.yBeforeTravel()).multiply(FLYING_VERTICAL_DRAG);
            merge(flown, into);
        }
    }

    // the first motion is made in place, since a second is rarely possible
    private Area next(MoveResult move, Area into) {
        return (written ? other : into).set(move.motion());
    }

    private void merge(Area motion, Area into) {
        if (written) {
            into.include(motion);
        }
        written = true;
    }

    @Override
    public boolean jumpsOutOfFluid(Tick tick, MoveResult move, Area velocity, Area into) {
        boolean mayBeInFluid = move.inWater().or(move.inLava()).canBeTrue();
        if (!mayBeInFluid
                || !jumpOutOfFluid.mayApply(move.horizontalCollision(), move.mayLeaveFluid())
                || !jumpOutOfFluid.mayBeFree(tick, velocity)) {
            return false;
        }
        jumpOutOfFluid.apply(velocity, into);
        return true;
    }
}
