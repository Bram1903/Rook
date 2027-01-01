/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;

public interface MaxSpeed {

    void maxTick(Tick tick, Area into);

    default double maxTicks(Tick tick) {
        return Double.POSITIVE_INFINITY;
    }

    default void maxJump(Tick tick, Area into) {}

    default void lift(Tick tick, Branch branch) {}
}
