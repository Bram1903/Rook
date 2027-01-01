/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.setting;

import org.jetbrains.annotations.ApiStatus;

import java.util.Objects;

/**
 * A punishment of a check: a command and the violations to run at. Immutable.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookPunishmentStep {

    /**
     * Creates a step.
     *
     * @param threshold the violations to run at
     * @param command the name of a command under {@code commands} in {@code checks.yml}, such as {@code ban}
     * @return the step
     * @throws IllegalArgumentException if {@code command} is blank
     * @since 1.0.0
     */
    static RookPunishmentStep of(RookThreshold threshold, String command) {
        if (command.isBlank()) {
            throw new IllegalArgumentException("A step needs a command");
        }
        return new PunishmentStep(Objects.requireNonNull(threshold, "threshold"), command);
    }

    /**
     * Returns the violations the command runs at.
     *
     * @return the threshold
     * @since 1.0.0
     */
    RookThreshold threshold();

    /**
     * Returns the command.
     *
     * @return the name of the command under {@code commands} in {@code checks.yml}
     * @since 1.0.0
     */
    String command();
}
