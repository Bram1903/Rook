/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.event;

import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

import java.nio.file.Path;

/**
 * Raised before the file of an unsaved recording is deleted. The file is deleted once all listeners return, so a
 * listener may take the time to upload it.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookRecordingDeleteEvent extends RookUserEvent {

    /**
     * Returns the file. It only exists until the listeners return.
     *
     * @return the file's absolute path
     * @since 1.0.0
     */
    Path file();

    /**
     * Returns information about the recording, such as its flags.
     *
     * @return the recording
     * @since 1.0.0
     */
    RookStoredRecording recording();
}
