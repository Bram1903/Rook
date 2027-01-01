/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.user.event;

import org.jetbrains.annotations.ApiStatus;

import java.util.OptionalDouble;

/**
 * Raised after the mouse sensitivity of a player was measured for the first time, or after it changed.
 *
 * @see ac.rook.api.user.RookUser#sensitivity()
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookSensitivityEvent extends RookUserEvent {

    /**
     * Returns the previous sensitivity.
     *
     * @return the sensitivity as in {@code options.txt}, from {@code 0} to {@code 1}, empty the first time
     * @since 1.0.0
     */
    OptionalDouble previous();

    /**
     * Returns the new sensitivity.
     *
     * @return the sensitivity as in {@code options.txt}, from {@code 0} to {@code 1}
     * @since 1.0.0
     */
    double sensitivity();
}
