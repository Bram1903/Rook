/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.boat;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.branch.MoveResult;
import ac.rook.core.simulation.push.fluid.PlayerCurrent;
import ac.rook.core.simulation.push.fluid.VehicleCurrent;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.BlockSpeedFactor;
import ac.rook.core.simulation.travel.Travel;
import ac.rook.core.simulation.vehicle.MaxSpeed;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;

public final class BoatTravel implements Travel, MaxSpeed {

    public static final double GRAVITY = 0.04; // AbstractBoat.getDefaultGravity
    private static final double MAX_SIDEWAYS = ControlBoat.FORWARD + PlayerCurrent.WATER_FLOW_SCALE;
    // AbstractBoat.floatBoat, a whole box deep
    private static final double MAX_UP = (FloatBoat.BUOYANCY_SCALE - GRAVITY) * FloatBoat.BUOYANT_DRAG;

    private final VehicleCurrent current;
    private final BoatStatus status = new BoatStatus();
    private final FloatBoat floatBoat = new FloatBoat();
    private final WaterLanding waterLanding = new WaterLanding();
    private final ControlBoat controlBoat;
    private final BlockSpeedFactor speedFactor = new BlockSpeedFactor();
    private final Area beforeFloat = new Area();

    public BoatTravel(Protocol protocol, Sine sine) {
        this.current = new VehicleCurrent(protocol);
        this.controlBoat = new ControlBoat(sine);
    }

    @Override
    public void beforeMove(Tick tick, Branch branch) {
        Area movement = branch.movement();
        status.update(tick);
        current.widen(tick, branch);
        beforeFloat.set(movement);
        floatBoat.apply(tick, status, movement);
        if (status.mayLandInWater()) {
            waterLanding.widen(tick, beforeFloat, branch);
        }
        controlBoat.apply(tick, branch);
    }

    @Override
    public boolean afterMove(Tick tick, MoveResult move, Area into) {
        speedFactor.apply(tick, into.set(move.motion()));
        return true;
    }

    @Override
    public boolean jumpsOutOfFluid(Tick tick, MoveResult move, Area velocity, Area into) {
        return false;
    }

    @Override
    public void maxTick(Tick tick, Area into) {
        into.x().set(-MAX_SIDEWAYS, MAX_SIDEWAYS);
        into.y().set(-GRAVITY, mayTouchWater(tick) ? MAX_UP : 0.0);
        into.z().set(-MAX_SIDEWAYS, MAX_SIDEWAYS);
    }

    @Override
    public void lift(Tick tick, Branch branch) {
        status.update(tick);
        if (status.mayLandInWater() && mayTouchWater(tick)) {
            waterLanding.lift(tick, branch);
        }
    }

    private static boolean mayTouchWater(Tick tick) {
        BlockCollision collision = tick.collision();
        return collision.water().touches().canBeTrue()
                || collision.fluidsAfter().water().touches().canBeTrue();
    }
}
