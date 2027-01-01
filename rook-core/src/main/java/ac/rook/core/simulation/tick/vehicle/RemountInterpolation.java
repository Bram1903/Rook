/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.vehicle;

// the interpolation of a vehicle its rider drives again, whose move is sent a tick late, InterpolationHandler.target
public enum RemountInterpolation {
    NONE,
    STARTS,
    GOES_ON,
    ENDS,
    ENDED_UNCONTROLLED
}
