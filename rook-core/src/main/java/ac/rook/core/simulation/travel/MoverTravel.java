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
import ac.rook.core.simulation.vehicle.MaxSpeed;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.simulation.vehicle.boat.BoatTravel;
import ac.rook.core.simulation.vehicle.ridden.RiddenTravel;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;

public final class MoverTravel implements Travel, MaxSpeed {

    private final Travel player;
    private final BoatTravel boat;
    private final RiddenTravel ridden;

    public MoverTravel(Protocol protocol, Sine sine) {
        this.player = new PlayerTravel(protocol, sine);
        this.boat = new BoatTravel(protocol, sine);
        this.ridden = new RiddenTravel(protocol, sine, player);
    }

    @Override
    public void beforeMove(Tick tick, Branch branch) {
        travel(tick).beforeMove(tick, branch);
    }

    private Travel travel(Tick tick) {
        return switch (tick.mover()) {
            case PLAYER -> player;
            case BOAT -> boat;
            default -> ridden;
        };
    }

    @Override
    public boolean afterMove(Tick tick, MoveResult move, Area into) {
        return travel(tick).afterMove(tick, move, into);
    }

    @Override
    public boolean jumpsOutOfFluid(Tick tick, MoveResult move, Area velocity, Area into) {
        return travel(tick).jumpsOutOfFluid(tick, move, velocity, into);
    }

    @Override
    public void maxTick(Tick tick, Area into) {
        maxSpeed(tick).maxTick(tick, into);
    }

    @Override
    public double maxTicks(Tick tick) {
        return maxSpeed(tick).maxTicks(tick);
    }

    private MaxSpeed maxSpeed(Tick tick) {
        return tick.mover() == Mover.BOAT ? boat : ridden;
    }

    @Override
    public void maxJump(Tick tick, Area into) {
        maxSpeed(tick).maxJump(tick, into);
    }

    @Override
    public void lift(Tick tick, Branch branch) {
        maxSpeed(tick).lift(tick, branch);
    }
}
