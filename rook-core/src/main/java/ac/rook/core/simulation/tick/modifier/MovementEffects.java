/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.modifier;

import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class MovementEffects {

    private final Span jumpBoost = new Span(-1);
    private final Span levitation = new Span(-1);
    private TriState slowFalling = TriState.FALSE;
    private TriState dolphinsGrace = TriState.FALSE;
    private TriState wasWeaving = TriState.FALSE;
    private TriState blindness = TriState.FALSE;
}
