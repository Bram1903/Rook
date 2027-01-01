/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden;

import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

final class ItemSteered {

    // Pig.getRiddenInput, Strider.getRiddenInput
    public void ride(Tick tick, Branch branch) {
        TriState dying = tick.vehicle().dying();
        float minForward = dying.canBeTrue() ? 0.0F : 1.0F;
        float maxForward = dying.canBeFalse() ? 1.0F : 0.0F;
        branch.input(0.0F, minForward, 0.0F, maxForward);
    }
}
