/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle.mount;

import ac.rook.core.math.Span;
import ac.rook.core.player.replica.vehicle.mount.state.boost.Boost;
import ac.rook.core.player.replica.vehicle.mount.state.boost.BoostStart;
import ac.rook.protocol.geometry.rotation.Sine;

final class ItemBasedSteering {

    private static final float BOOST = 1.15F; // ItemBasedSteering.boostFactor
    private static final long NEVER_SYNCED = Long.MIN_VALUE;

    private final Sine sine;
    private final Span factor = new Span();

    ItemBasedSteering(Sine sine) {
        this.sine = sine;
    }

    Span factor(Boost boost, long tick) {
        factor.clear();
        for (int index = 0; index < boost.possibleCount(); index++) {
            include(boost.possible(index), tick);
        }
        return factor.isEmpty() ? factor.set(1.0F) : factor;
    }

    private void include(BoostStart start, long tick) {
        if (start.earliest() == NEVER_SYNCED) {
            factor.include(1.0F);
            return;
        }
        if (start.earliest() > tick) {
            return;
        }
        long latestStart = Math.min(start.latest(), tick);
        long minTicks = tick - latestStart + 1;
        long maxTicks = Math.max(tick - start.earliest() + 1, minTicks);
        int total = start.boostTimeTotal();
        include(minTicks, total);
        include(maxTicks, total);
        include(Math.clamp(total / 2, minTicks, maxTicks), total);
        include(Math.clamp(total / 2 + 1, minTicks, maxTicks), total);
        include(Math.clamp(total + 1L, minTicks, maxTicks), total); // the last one, past the half circle
    }

    private void include(long boostTime, int total) {
        boolean boosting = boostTime <= total + 1L;
        if (!boosting) {
            factor.include(1.0F);
        } else if (total <= 0) {
            factor.include(1.0F - BOOST).include(1.0F + BOOST);
        } else {
            factor.include(1.0F + BOOST * sine.sin((float) boostTime / total * (float) Math.PI));
        }
    }
}
