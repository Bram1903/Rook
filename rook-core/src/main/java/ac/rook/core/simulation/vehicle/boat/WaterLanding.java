/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.boat;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;

final class WaterLanding {

    private static final double SURFACE_OFFSET = 0.101; // AbstractBoat.floatBoat, a boat out of the air

    void widen(Tick tick, Area beforeFloat, Branch branch) {
        Area movement = branch.movement();
        movement.x().include(beforeFloat.x());
        movement.y().include(beforeFloat.y()).include(0.0);
        movement.z().include(beforeFloat.z());
        lift(tick, branch);
    }

    void lift(Tick tick, Branch branch) {
        double fromTop =
                SURFACE_OFFSET - tick.vehicle().height() - tick.previous().y();
        branch.lift()
                .set(tick.vehicle().boat().waterLevelAbove())
                .add(fromTop, fromTop)
                .include(0.0);
    }
}
