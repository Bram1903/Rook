/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.player;

import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class TickSpin {

    private final Span strength = new Span(0.0);

    private TriState launch = TriState.FALSE;
    private TriState wasAutoSpinAttack = TriState.FALSE;
    private boolean mayHop;
    private boolean mayHaveHopped;
    private boolean spinning;
    private boolean mayBounce;
    private boolean mayHaveBounced;
}
