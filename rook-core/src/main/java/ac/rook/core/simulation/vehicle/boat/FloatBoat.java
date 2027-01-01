/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.boat;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;

final class FloatBoat {

    static final double BUOYANCY_SCALE = BoatTravel.GRAVITY / 0.65; // AbstractBoat.floatBoat
    static final double BUOYANT_DRAG = 0.75; // AbstractBoat.floatBoat
    private static final double FLOW_SINK = 7.0E-4; // AbstractBoat.floatBoat, UNDER_FLOWING_WATER
    private static final double UNDER_WATER_BUOYANCY = 0.01F; // AbstractBoat.floatBoat, UNDER_WATER

    private final Span floated = new Span();

    void apply(Tick tick, BoatStatus status, Area movement) {
        Span decay = status.decay();
        movement.x().multiply(decay.min(), decay.max());
        movement.z().multiply(decay.min(), decay.max());
        Span y = movement.y();
        Span gravity = tick.attributes().gravity();
        double height = tick.vehicle().height();
        floated.clear();
        if (status.mayBeOutOfWater()) {
            floated.include(y.min() - gravity.max()).include(y.max() - gravity.min());
        }
        if (status.mayBeUnderFlow()) {
            floated.include(y.min() - FLOW_SINK).include(y.max() - FLOW_SINK);
        }
        if (status.mayBeUnderWater()) {
            includeBuoyant(y, gravity, UNDER_WATER_BUOYANCY, UNDER_WATER_BUOYANCY);
        }
        if (status.mayFloat()) {
            includeBuoyant(
                    y, gravity, status.depth().min() / height, status.depth().max() / height);
        }
        y.set(floated);
    }

    private void includeBuoyant(Span y, Span gravity, double minBuoyancy, double maxBuoyancy) {
        floated.include((y.min() - gravity.max() + minBuoyancy * BUOYANCY_SCALE) * BUOYANT_DRAG)
                .include((y.max() - gravity.min() + maxBuoyancy * BUOYANCY_SCALE) * BUOYANT_DRAG);
    }
}
