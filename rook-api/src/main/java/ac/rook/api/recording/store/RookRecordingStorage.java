/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.store;

import ac.rook.api.recording.RookRecordings;
import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Stores the recordings of a network, so every server can find and replay them. A plugin can implement this for its own
 * storage and register it with {@link RookRecordings#registerStorage}.
 *
 * <p>Every method may block and has to be thread-safe. Rook calls them from several threads at once, but never from a
 * server or connection thread. A recording stays on the disk of its server until {@link #save} returns. If that fails,
 * Rook tries again later, even after a restart, and alerts staff if it keeps failing.
 *
 * <p>Recordings can be larger than 100 MiB, so do not read them into memory at once. Stream the file, such as with
 * {@link java.nio.file.Files#copy(Path, java.io.OutputStream)}.
 *
 * <p>Rook does not delete old recordings from the storage of a plugin.
 *
 * <p>Plugins that depend on Rook are disabled first, so recordings saved while the server stops are stored after the
 * next start. If a server loses its disk on a restart, such as in a container, {@code work-folder} in
 * {@code storage.yml} has to be on a volume.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public interface RookRecordingStorage {

    /**
     * Stores a recording. It can be called again for a recording that is already stored, which should change nothing.
     *
     * @param recording the recording
     * @param file the file, which must not be moved or deleted
     * @throws RookStorageFullException if the storage is full
     * @throws RookRecordingNotAcceptedException if this recording can never be stored
     * @throws IOException if it could not be stored
     * @since 1.0.0
     */
    void save(RookStoredRecording recording, Path file) throws IOException;

    /**
     * Finds recordings.
     *
     * @param query the query
     * @return the recordings, newest first, at most {@link RookRecordingQuery#MAX_RESULTS}
     * @throws IOException if they could not be read
     * @since 1.0.0
     */
    List<RookStoredRecording> find(RookRecordingQuery query) throws IOException;

    /**
     * Downloads the file of a recording to this server, for a replay.
     *
     * @param recording the recording
     * @param target the file to write to. Replace it if it exists
     * @return {@code false} if the recording does not exist
     * @throws IOException if it could not be read
     * @since 1.0.0
     */
    boolean load(RookStoredRecording recording, Path target) throws IOException;

    /**
     * Deletes a recording. Does nothing if it does not exist.
     *
     * @param recording the recording
     * @throws IOException if it could not be deleted
     * @since 1.0.0
     */
    void delete(RookStoredRecording recording) throws IOException;
}
