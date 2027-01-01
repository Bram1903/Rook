/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.event;

import ac.rook.api.event.RookEvent;
import ac.rook.api.recording.RookRecordings;
import ac.rook.api.recording.store.RookStoredRecording;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised after the storage has stored a recording of this server. Use it to add recordings to a database, for example.
 * This can be long after the {@link RookRecordingSaveEvent}, even after a restart.
 *
 * <p>Raised on a separate thread, one at a time, after all plugins are enabled. For recordings stored while the server
 * stops, it is raised after the next start, except with {@code type: local} in {@code storage.yml}. After a crash, an
 * event can be raised twice or be missing. A plugin that needs every recording should regularly compare with
 * {@link RookRecordings#storage()}.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookRecordingStoredEvent extends RookEvent {

    /**
     * Returns the recording.
     *
     * @return the recording
     * @since 1.0.0
     */
    RookStoredRecording recording();
}
