/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

import ac.rook.core.math.Span;
import lombok.Getter;

final class GcdSearch {

    private static final double FOUND = 40.0; // confidence, in bits

    private final double smallest;
    private final double largest;

    @Getter
    private final GcdRange gcd = new GcdRange();

    private final Span counts = new Span();
    private final GcdConfidence confidence = new GcdConfidence();

    GcdSearch(double smallest, double largest) {
        this.smallest = smallest;
        this.largest = largest;
    }

    boolean found() {
        return confidence.bits() >= FOUND && gcd.max() >= smallest && gcd.min() <= largest;
    }

    void clear() {
        gcd.clear();
        confidence.clear();
    }

    void rotated(double rotation, double rounding) {
        if (gcd.isEmpty()) {
            start(rotation, rounding);
        } else if (gcd.collectCounts(rotation, rounding, counts)) {
            long count = (long) Math.rint(counts.middle());
            if (count > 0 && counts.contains(count)) {
                add(rotation, rounding, count);
            } else {
                divide(rotation, rounding);
            }
        } else if (rounding < rotation * gcd.error()) {
            start(rotation, rounding);
        }
    }

    private void add(double rotation, double rounding, long count) {
        confidence.add(count, counts);
        gcd.fit(rotation, rounding, count);
        if (confidence.bits() >= FOUND && gcd.multiplyByCommonCount()) {
            confidence.clear();
        }
    }

    private void divide(double rotation, double rounding) {
        if (gcd.divide(rotation, rounding, smallest)) {
            confidence.clear();
        } else {
            start(rotation, rounding);
        }
    }

    private void start(double rotation, double rounding) {
        clear();
        if (rotation + rounding >= smallest) {
            gcd.start(rotation, rounding);
        }
    }
}
