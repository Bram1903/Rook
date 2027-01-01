/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.store;

import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;

/**
 * Thrown by a {@link RookRecordingStorage} that can never store a recording, such as one that is too large. Rook does
 * not try again. It moves the file to its {@code damaged} folder and logs it.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public final class RookRecordingNotAcceptedException extends IOException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message the reason, which is logged
     * @since 1.0.0
     */
    public RookRecordingNotAcceptedException(String message) {
        super(message);
    }
}
