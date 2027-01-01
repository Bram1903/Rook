/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

import ac.rook.core.math.Span;

final class GcdConfidence {

    private static final double MAX_OF_ROTATION = 4.0;

    private double bits;
    private long lastCount;
    private long countBefore;

    double bits() {
        return bits;
    }

    void clear() {
        bits = 0.0;
        lastCount = 0;
        countBefore = 0;
    }

    void add(long count, Span counts) {
        if (count != lastCount && count != countBefore) {
            bits += Math.min(MAX_OF_ROTATION, -Math.log(counts.width()) / Math.log(2.0));
        }
        countBefore = lastCount;
        lastCount = count;
    }
}
