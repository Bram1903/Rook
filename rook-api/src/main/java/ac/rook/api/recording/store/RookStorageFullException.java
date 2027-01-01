/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.store;

import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;

/**
 * Thrown by a {@link RookRecordingStorage} that is full. Rook alerts staff and tries again every few minutes.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public final class RookStorageFullException extends IOException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message the message shown to staff
     * @since 1.0.0
     */
    public RookStorageFullException(String message) {
        super(message);
    }
}
