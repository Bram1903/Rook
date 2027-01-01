/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.vehicle;

import ac.rook.core.math.Area;
import lombok.Getter;
import lombok.Setter;

// the interpolation of a vehicle that goes on under its rider, InterpolationHandler.interpolate
@Getter
@Setter
public final class TickInterpolation {

    private final Area movement = new Area();
    private RemountInterpolation remount = RemountInterpolation.NONE;
    private int sentTicks = 1; // ServerboundMoveVehiclePacket.fromEntity sends it a tick late, so the last has two
    private boolean mayStop;
    private boolean ended;
    private boolean mayStepUp; // Entity.collide, onto a block on its way
}
