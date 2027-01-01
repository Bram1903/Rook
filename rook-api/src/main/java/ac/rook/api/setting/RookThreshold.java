/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.setting;

import org.jetbrains.annotations.ApiStatus;

/**
 * The violations at which something happens: at a fixed number, and optionally again at an interval after that.
 * Immutable.
 *
 * <p>For example, {@code RookThreshold.of(3, 10)} is reached at 3, 13, 23 and so on.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookThreshold {

    /**
     * Creates a threshold that is reached once.
     *
     * @param violations the violations, 1 or more
     * @return the threshold
     * @throws IllegalArgumentException if {@code violations} is below 1
     * @since 1.0.0
     */
    static RookThreshold at(int violations) {
        return of(violations, 0);
    }

    /**
     * Creates a threshold that is reached repeatedly.
     *
     * @param at the violations of the first time, 1 or more
     * @param every the violations between each next time, {@code 0} for once
     * @return the threshold
     * @throws IllegalArgumentException if {@code at} is below 1 or {@code every} is below 0
     * @since 1.0.0
     */
    static RookThreshold of(int at, int every) {
        if (at < 1 || every < 0) {
            throw new IllegalArgumentException("Invalid threshold: at " + at + ", every " + every);
        }
        return new Threshold(at, every);
    }

    /**
     * Creates a threshold that is never reached.
     *
     * @return the threshold
     * @since 1.0.0
     */
    static RookThreshold never() {
        return new Threshold(0, 0);
    }

    /**
     * Returns the violations of the first time.
     *
     * @return the violations, {@code 0} for never
     * @since 1.0.0
     */
    int at();

    /**
     * Returns the violations between each next time.
     *
     * @return the violations, {@code 0} for once
     * @since 1.0.0
     */
    int every();
}
