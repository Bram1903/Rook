/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.fluid;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

public final class Geyser {

    private static final double LAUNCH_FORCE = 0.2F; // PotentSulfurBlockEntity.GEYSER_LAUNCH_FORCE
    private static final double MAX_LAUNCH_SPEED = 0.3F + 4 * 0.1; // LAUNCH_ENTITY_TICKER, four water blocks at most

    public void widen(Tick tick, TriState flying, Area velocity) {
        if (tick.collision().geysers() == 0 || flying.isTrue()) {
            return;
        }
        Span y = velocity.y();
        double max = y.max();
        for (int geyser = 0; geyser < tick.collision().geysers() && max < MAX_LAUNCH_SPEED; geyser++) {
            max += LAUNCH_FORCE;
        }
        y.include(max);
    }

    public void widenMounted(Tick tick, Span y) {
        int launches = tick.vehicle().mount().geysers() * tick.vehicle().mount().ticks();
        double speed = Math.min(launches * LAUNCH_FORCE, MAX_LAUNCH_SPEED + LAUNCH_FORCE);
        y.add(0.0, speed * tick.vehicle().interpolation().sentTicks());
    }
}
