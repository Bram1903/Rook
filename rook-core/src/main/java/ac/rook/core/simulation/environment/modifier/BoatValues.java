/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.modifier;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.boat.BoatTravel;
import ac.rook.core.state.TriState;

public final class BoatValues {

    private static final int NO_EFFECT = -1;

    public void applyTo(Tick tick) {
        tick.attributes().gravity().set(BoatTravel.GRAVITY);
        tick.attributes().stepHeight().set(0.0);
        tick.attributes().movementEfficiency().set(0.0);
        tick.attributes().bounciness().set(0.0);
        tick.effects().jumpBoost().set(NO_EFFECT);
        tick.effects().levitation().set(NO_EFFECT);
        tick.effects().slowFalling(TriState.FALSE).wasWeaving(TriState.FALSE);
    }
}
