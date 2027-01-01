/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result;

import ac.rook.core.state.TriState;
import lombok.Getter;

import java.util.Locale;

public final class OnGround {

    @Getter
    private TriState valid = TriState.TRUE;

    private double sentY;

    public void sent(TriState ground, double y) {
        valid = ground;
        sentY = y;
    }

    public void clear() {
        valid = TriState.TRUE;
    }

    public String details() {
        return String.format(Locale.ROOT, "on the ground at y %.4f, no block under it", sentY);
    }
}
