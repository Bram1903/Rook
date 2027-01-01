/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden;

import ac.rook.core.entity.position.YawRange;
import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class RiddenMount {

    private final Span speedAttribute = new Span(0.0);
    private final YawRange yaws = new YawRange();
    private TriState jumps = TriState.FALSE;
    private float jumpScale;
    private TriState ignoresInput = TriState.FALSE;
    private TriState floats = TriState.FALSE;
    private TriState staysInPlace = TriState.FALSE;
    private float riderYaw;
    private float riderPitch;

    public RiddenMount clear() {
        jumps = TriState.FALSE;
        ignoresInput = TriState.FALSE;
        floats = TriState.FALSE;
        staysInPlace = TriState.FALSE;
        return this;
    }
}
