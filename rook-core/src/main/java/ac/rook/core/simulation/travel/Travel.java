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

public interface Travel {

    void beforeMove(Tick tick, Branch branch);

    boolean afterMove(Tick tick, MoveResult move, Area into);

    boolean jumpsOutOfFluid(Tick tick, MoveResult move, Area velocity, Area into);
}
