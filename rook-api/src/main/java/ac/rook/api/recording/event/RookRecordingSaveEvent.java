/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.event;

import ac.rook.api.recording.RookRecordingLabel;
import ac.rook.api.recording.RookRecordingSaveReason;
import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Raised after a recording was saved.
 *
 * <p>Raised once the file is complete. It is not raised on a connection thread or a server thread, and the player has
 * usually left. Other recordings wait until the listeners return.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookRecordingSaveEvent extends RookUserEvent {

    /**
     * Returns the saved file on this server. Rook deletes it later, depending on {@code recordings} in
     * {@code config.yml} and the storage, so copy the file to keep it. It can be larger than 100 MiB, so do not read it
     * into memory at once.
     *
     * @return the file's absolute path
     * @since 1.0.0
     */
    Path file();

    /**
     * Returns information about the recording, such as its id. Use the id to find it in
     * {@link ac.rook.api.recording.RookRecordings#storage()}. Unless the storage is local, a
     * {@link RookRecordingStoredEvent} follows once the recording is stored there.
     *
     * @return the recording
     * @since 1.0.0
     */
    RookStoredRecording recording();

    /**
     * Returns why the recording was saved.
     *
     * @return the reason, {@link RookRecordingSaveReason#LABELLED} for a requested recording
     * @since 1.0.0
     */
    RookRecordingSaveReason reason();

    /**
     * Returns the label of a requested recording.
     *
     * @return the label, empty for an automatic recording
     * @since 1.0.0
     */
    Optional<RookRecordingLabel> label();
}
