/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording;

import org.jetbrains.annotations.ApiStatus;

/**
 * What a requested recording shows.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookRecordingLabel {
    /**
     * The player is legit.
     *
     * @since 1.0.0
     */
    LEGIT,
    /**
     * The player is cheating.
     *
     * @since 1.0.0
     */
    CHEATING,
    /**
     * Not specified. Recordings requested by a plugin always have this label.
     *
     * @since 1.0.0
     */
    UNKNOWN
}
