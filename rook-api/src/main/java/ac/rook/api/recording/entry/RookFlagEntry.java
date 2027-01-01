/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.entry;

import org.jetbrains.annotations.ApiStatus;

/**
 * A flag of another anticheat or a plugin. A replay shows it like a flag of Rook: in the chat, on the boss bar and in
 * the list of flags.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookFlagEntry extends RookRecordingEntry {

    /**
     * Returns the name of the check.
     *
     * @return the check
     * @since 1.0.0
     */
    String check();

    /**
     * Returns the violations of the player, including this flag.
     *
     * @return the violations, 1 or more
     * @since 1.0.0
     */
    int violations();

    /**
     * Returns the details of the flag.
     *
     * @return the details, empty for none
     * @since 1.0.0
     */
    String details();

    /**
     * Builds a {@link RookFlagEntry}.
     *
     * @since 1.0.0
     */
    @ApiStatus.NonExtendable
    interface Builder extends RookRecordingEntry.Builder<Builder> {

        /**
         * Sets the violations of the player, including this flag.
         *
         * @param violations the violations, 1 or more
         * @return this builder
         * @throws IllegalArgumentException if {@code violations} is below 1
         * @since 1.0.0
         */
        Builder violations(int violations);

        /**
         * Sets the details of the flag.
         *
         * @param details the details
         * @return this builder
         * @since 1.0.0
         */
        Builder details(String details);

        @Override
        RookFlagEntry build();
    }
}
