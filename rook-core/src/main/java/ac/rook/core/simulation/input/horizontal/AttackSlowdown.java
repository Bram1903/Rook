/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input.horizontal;

import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;

public final class AttackSlowdown {

    private static final double SLOWDOWN = 0.6; // Player.attack

    public void apply(Tick tick, Branch branch) {
        if (!branch.attackSlowed()) {
            return;
        }
        branch.movement().x().multiply(SLOWDOWN, SLOWDOWN);
        branch.movement().z().multiply(SLOWDOWN, SLOWDOWN);
    }
}
