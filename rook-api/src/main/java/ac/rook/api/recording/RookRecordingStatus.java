/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording;

import org.jetbrains.annotations.ApiStatus;

/**
 * The recording status of a player.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookRecordingStatus {

    /**
     * The player is not recorded.
     *
     * @since 1.0.0
     */
    NOT_RECORDED,

    /**
     * The player will be recorded from their next connection.
     *
     * @since 1.0.0
     */
    WAITING,

    /**
     * The player is recorded because {@code recordings.everyone} in {@code config.yml} is on. The recording is only
     * saved for the reasons in {@code recordings.save}.
     *
     * @since 1.0.0
     */
    AUTOMATIC,

    /**
     * The player is recorded because of {@code /rook record} or a plugin. The recording is always saved.
     *
     * @since 1.0.0
     */
    REQUESTED
}
