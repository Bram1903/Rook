/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.modifier;

import ac.rook.core.math.Span;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class TickFluid {

    private final Span jumpThreshold = new Span(0.4);
    private float waterDrag = 0.8F;
    private float waterSlowDown = 0.8F;
    private float lavaDrag = 0.5F;
    private boolean maySwim;
    private boolean mayHaveSwum;
    private boolean mayStartDry;
    private boolean mayBeUnderWater;
}
