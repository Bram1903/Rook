/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.ground;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.setback.RunningSetback;
import ac.rook.core.simulation.tick.Tick;
import lombok.RequiredArgsConstructor;

// a player keeps the ground it stands on through a teleport, but not one that only an impossible move got it to
@RequiredArgsConstructor
public final class UnreachedGround {

    private final OnGroundTracker onGroundTracker;
    private final RunningSetback setback;
    private boolean unreached;

    public void applyTo(Tick tick) {
        if (unreached && tick.teleports().teleported() && !onGroundTracker.mayStartOnGround()) {
            tick.previous().onGround(false);
        }
    }

    public void simulated(Tick tick, SimulationResult result) {
        boolean goesBack = tick.teleports().positionPending() || setback.running();
        unreached = !result.possible() || unreached && goesBack;
    }
}
