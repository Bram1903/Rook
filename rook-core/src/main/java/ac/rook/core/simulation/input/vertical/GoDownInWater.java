/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input.vertical;

import ac.rook.core.simulation.branch.Branch;

public final class GoDownInWater {

    private static final float GO_DOWN = 0.04F; // LivingEntity.goDownInWater

    public void apply(Branch branch) {
        if (branch.inWater() && branch.keys().shift()) {
            branch.movement().y().add(-GO_DOWN, -GO_DOWN);
        }
    }
}
