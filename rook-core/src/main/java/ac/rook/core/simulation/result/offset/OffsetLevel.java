/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result.offset;

import lombok.Getter;

public final class OffsetLevel {

    // weighs so much that two of them pass the limit of SimulationPreset.BALANCED
    private static final double MIN_OFFSET = 0.03;
    // a tick, so a level at the limit of SimulationPreset.BALANCED is gone in a second
    private static final double DECAY = 0.005;
    private static final double MAX_LIMITS = 2.0;
    private static final double MAX_OFFSET = 1_000.0; // weighs past every limit

    @Getter
    private double level;

    @Getter
    private double limit;

    public void add(double offset, double limit) {
        this.limit = limit;
        level = Math.min(level + weight(offset), limit * MAX_LIMITS);
    }

    public void decay(double limit) {
        this.limit = limit;
        level = Math.max(0.0, level - DECAY);
    }

    public boolean overLimit() {
        return level > limit;
    }

    static double weight(double offset) {
        double clamped = offset <= MAX_OFFSET ? Math.max(offset, MIN_OFFSET) : MAX_OFFSET;
        return 100.0 * clamped * clamped / (1.0 + 4.0 * clamped);
    }
}
