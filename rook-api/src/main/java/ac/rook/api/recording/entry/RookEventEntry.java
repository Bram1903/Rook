/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.entry;

import org.jetbrains.annotations.ApiStatus;

/**
 * An event, such as a player choosing a kit. A replay shows it in the chat unless it is hidden.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookEventEntry extends RookRecordingEntry {

    /**
     * Returns the name of the event.
     *
     * @return the name
     * @since 1.0.0
     */
    String name();

    /**
     * Returns the details.
     *
     * @return the details, empty for none
     * @since 1.0.0
     */
    String details();

    /**
     * Returns whether a replay does not show the event.
     *
     * @return {@code true} if it is hidden
     * @since 1.0.0
     */
    boolean hidden();

    /**
     * Builds a {@link RookEventEntry}.
     *
     * @since 1.0.0
     */
    @ApiStatus.NonExtendable
    interface Builder extends RookRecordingEntry.Builder<Builder> {

        /**
         * Sets the details.
         *
         * @param details the details
         * @return this builder
         * @since 1.0.0
         */
        Builder details(String details);

        /**
         * Hides the event in replays. A plugin can show it itself with
         * {@link ac.rook.api.replay.event.RookReplayEntryEvent}.
         *
         * @return this builder
         * @since 1.0.0
         */
        Builder hidden();

        @Override
        RookEventEntry build();
    }
}
