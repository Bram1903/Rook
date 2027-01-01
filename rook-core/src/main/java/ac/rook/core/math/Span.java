/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.math;

import lombok.Getter;

public final class Span {

    @Getter
    private double min;

    @Getter
    private double max;

    public Span() {}

    public Span(double value) {
        set(value);
    }

    public Span set(double value) {
        min = value;
        max = value;
        return this;
    }

    public Span set(double first, double second) {
        min = Math.min(first, second);
        max = Math.max(first, second);
        return this;
    }

    public Span set(Span other) {
        min = other.min;
        max = other.max;
        return this;
    }

    public Span clear() {
        min = Double.POSITIVE_INFINITY;
        max = Double.NEGATIVE_INFINITY;
        return this;
    }

    public Span include(double value) {
        min = Math.min(min, value);
        max = Math.max(max, value);
        return this;
    }

    public Span include(Span other) {
        min = Math.min(min, other.min);
        max = Math.max(max, other.max);
        return this;
    }

    public Span add(double minAmount, double maxAmount) {
        min += minAmount;
        max += maxAmount;
        return this;
    }

    public Span multiply(double factor) {
        return set(min * factor, max * factor);
    }

    public Span multiply(double minFactor, double maxFactor) {
        double first = min * minFactor;
        double second = min * maxFactor;
        double third = max * minFactor;
        double fourth = max * maxFactor;
        min = Math.min(Math.min(first, second), Math.min(third, fourth));
        max = Math.max(Math.max(first, second), Math.max(third, fourth));
        return this;
    }

    public boolean isEmpty() {
        return min > max;
    }

    public boolean isPoint() {
        return min == max;
    }

    public boolean contains(double value) {
        return min <= value && value <= max;
    }

    public double middle() {
        return (min + max) / 2.0;
    }

    public double width() {
        return max - min;
    }

    public double distanceTo(double value) {
        if (value < min) {
            return min - value;
        }
        return value > max ? value - max : 0.0;
    }

    public double distanceTo(double otherMin, double otherMax) {
        return Math.max(0.0, Math.max(otherMin - max, min - otherMax));
    }

    public boolean sameAs(Span other) {
        return min == other.min && max == other.max;
    }

    @Override
    public String toString() {
        return isPoint() ? String.valueOf(min) : "[" + min + ", " + max + "]";
    }
}
