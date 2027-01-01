/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording;

import org.jetbrains.annotations.ApiStatus;

/**
 * The reason a recording was saved.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookRecordingSaveReason {
    /**
     * The player was punished.
     *
     * @since 1.0.0
     */
    PUNISHED,
    /**
     * Rook disconnected the player.
     *
     * @since 1.0.0
     */
    DISCONNECTED,
    /**
     * A check flagged the player.
     *
     * @since 1.0.0
     */
    FLAGGED,
    /**
     * A check mitigated.
     *
     * @since 1.0.0
     */
    MITIGATED,
    /**
     * A staff member or a plugin added a note.
     *
     * @since 1.0.0
     */
    NOTED,
    /**
     * A staff member or a plugin requested it.
     *
     * @since 1.0.0
     */
    LABELLED,
    /**
     * The server saves every recording.
     *
     * @since 1.0.0
     */
    ALWAYS,

    /**
     * A plugin saved it with a {@link ac.rook.api.recording.event.RookRecordingDiscardEvent} or
     * {@link RookRecordings#save}.
     *
     * @since 1.0.0
     */
    PLUGIN
}
