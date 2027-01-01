/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.vehicle;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.vehicle.ridden.RiddenMount;
import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class TickVehicle {

    private final TickMount mount = new TickMount();
    private final TickInterpolation interpolation = new TickInterpolation();
    private final TickSeat seat = new TickSeat();
    private final TickBoat boat = new TickBoat();
    private final RiddenMount ridden = new RiddenMount();
    private final UncontrolledMount uncontrolledMount = new UncontrolledMount();
    private final Area lastMotion = new Area().set(0.0, 0.0, 0.0); // of the vehicle itself, without an interpolation
    private final Area teleportMotion = new Area().set(0.0, 0.0, 0.0);

    private TriState passenger = TriState.FALSE;
    private int id;
    private boolean moved;
    private boolean unsentMove;
    private boolean uncontrolled;
    private boolean mayStartInAir;
    private boolean fadingInput; // of a rider whose camera was another entity
    private boolean mayPassFluid;
    private boolean teleporting;
    private TriState dying = TriState.FALSE;
    private TriState ticked = TriState.TRUE;
    private boolean dismounted;
    private boolean dismountedEarlier; // while its level loaded, and this is its first move since
    private double height;

    public boolean mounting() {
        return mount.ticks() > 0;
    }

    public boolean mayInterpolate() {
        return interpolation.remount() != RemountInterpolation.NONE;
    }

    public boolean hasTwoMoves() {
        return mount.ticks() > 1 && interpolation.sentTicks() > 1;
    }
}
