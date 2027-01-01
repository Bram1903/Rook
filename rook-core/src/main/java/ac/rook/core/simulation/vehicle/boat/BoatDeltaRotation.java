/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.boat;

import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.world.entity.player.input.Input;

// AbstractBoat.floatBoat leaves a part of the rotation of the tick before, and controlBoat adds a degree for a side key
public final class BoatDeltaRotation {

    private final BoatStatus status = new BoatStatus();
    private final Span speed = new Span().clear();

    public void clear() {
        speed.clear();
    }

    public void collect(Tick tick, Span into) {
        if (speed.isEmpty()) {
            return;
        }
        status.update(tick);
        Span decay = status.decay();
        double maxDecay =
                status.mayLandInWater() ? 1.0 : decay.max(); // AbstractBoat.floatBoat, the tick it lands in water
        into.set(speed).multiply(decay.min(), maxDecay);
        int min = 1;
        int max = -1;
        for (int index = 0; index < tick.keys().possibleCount(); index++) {
            int rotation = rotation(tick.keys().possible(index));
            min = Math.min(min, rotation);
            max = Math.max(max, rotation);
        }
        into.add(min, max);
    }

    private static int rotation(Input keys) {
        return (keys.right() ? 1 : 0) - (keys.left() ? 1 : 0);
    }

    public void update(double degrees, double rounding) {
        speed.set(degrees - rounding, degrees + rounding);
    }
}
