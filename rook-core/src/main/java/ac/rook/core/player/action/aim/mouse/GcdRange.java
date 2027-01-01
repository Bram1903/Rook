/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

import ac.rook.core.math.Span;

final class GcdRange {

    private static final double MAX_ERROR = 0.02; // of a remainder, above it nothing can be divided by it
    private static final double MAX_WIDTH = 0.5; // of a count, above it a rotation says too little
    private static final double PRECISE = 1.0E-5;

    private final Span range = new Span();

    private long commonCount;

    GcdRange() {
        range.clear();
    }

    void clear() {
        range.clear();
        commonCount = 0;
    }

    boolean isEmpty() {
        return range.isEmpty();
    }

    double min() {
        return range.min();
    }

    double max() {
        return range.max();
    }

    double middle() {
        return range.middle();
    }

    double error() {
        return range.width() / 2.0 / range.middle();
    }

    void set(GcdRange other) {
        range.set(other.min(), other.max());
        commonCount = other.commonCount;
    }

    boolean collectCounts(double rotation, double rounding, Span into) {
        into.set((rotation - rounding) / max(), (rotation + rounding) / min());
        return into.width() <= MAX_WIDTH;
    }

    void start(double rotation, double rounding) {
        range.set(rotation - rounding, rotation + rounding);
        commonCount = 0;
    }

    void fit(double rotation, double rounding, long count) {
        if (error() > PRECISE) {
            range.set(
                    Math.max(range.min(), (rotation - rounding) / count),
                    Math.min(range.max(), (rotation + rounding) / count));
        }
        commonCount = greatestCommonDivisor(count, commonCount);
    }

    // where it fitted in every rotation an even number of times, twice as much is the greatest
    boolean multiplyByCommonCount() {
        long common = commonCount;
        commonCount = 0;
        if (common <= 1) {
            return false;
        }
        range.multiply(common);
        return true;
    }

    // Euclid's algorithm, with the rounding of both
    boolean divide(double rotation, double rounding, double smallest) {
        double larger = rotation;
        double largerError = rounding;
        double smaller = range.middle();
        double smallerError = range.width() / 2.0;
        if (larger < smaller) {
            larger = range.middle();
            largerError = range.width() / 2.0;
            smaller = rotation;
            smallerError = rounding;
        }
        while (smaller + smallerError >= smallest && smallerError <= smaller * MAX_ERROR) {
            double count = Math.rint(larger / smaller);
            double remainder = Math.abs(larger - count * smaller);
            double error = largerError + count * smallerError;
            if (remainder <= error) {
                start(smaller, smallerError);
                return true;
            }
            larger = smaller;
            largerError = smallerError;
            smaller = remainder;
            smallerError = error;
        }
        return false;
    }

    private static long greatestCommonDivisor(long first, long second) {
        long larger = first;
        long smaller = second;
        while (smaller != 0) {
            long remainder = larger % smaller;
            larger = smaller;
            smaller = remainder;
        }
        return larger;
    }
}
