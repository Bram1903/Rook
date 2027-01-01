/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.vehicle;

import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class TickBoat {

    private final Span landFriction = new Span();
    private final Span waterLevel = new Span();
    private final Span waterLevelAbove = new Span();
    private TriState onLand = TriState.FALSE;
    private TriState inWater = TriState.UNKNOWN;
    private TriState underWater = TriState.UNKNOWN;
    private TriState underFlowingWater = TriState.UNKNOWN;
    private TriState wasInAir = TriState.UNKNOWN;

    public void clearStatus() {
        onLand = TriState.UNKNOWN;
        inWater = TriState.UNKNOWN;
        underWater = TriState.UNKNOWN;
        underFlowingWater = TriState.UNKNOWN;
    }
}
