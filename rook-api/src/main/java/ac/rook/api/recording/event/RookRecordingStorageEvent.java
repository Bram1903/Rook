/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.event;

import ac.rook.api.event.RookEvent;
import ac.rook.api.recording.store.RookStorageStatus;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised when the storage stops accepting recordings, or accepts them again. Until then, recordings wait on this
 * server.
 *
 * <p>Raised when staff are alerted about it, not on a server thread. Never raised with {@code type: local} in
 * {@code storage.yml}.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookRecordingStorageEvent extends RookEvent {

    /**
     * Returns the status of the storage.
     *
     * @return the status
     * @since 1.0.0
     */
    RookStorageStatus status();

    /**
     * Returns the cause of the problem.
     *
     * @return the cause, empty if the storage works again
     * @since 1.0.0
     */
    String cause();
}
