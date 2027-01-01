/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage;

import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.storage.upload.UploadStatus;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;

// takes the recordings of this server and has the file of any that is stored
public interface RecordingStorage extends AutoCloseable {

    // whether other servers use the same store
    boolean shared();

    // the one in use now, which a reload may replace
    RecordingStore store();

    // after a reload
    default void use(RecordingStore replacement) {}

    // moves the file, and passes on where it is before anything else happens to it. On the recording thread
    void save(RecordingDetails details, Path file, SavedListener saved) throws IOException;

    // one a plugin has the file of, which stays where it is. On any thread
    void add(RecordingDetails details, Path file) throws IOException;

    // one of an earlier run, which resume() goes on with
    void saveEarlier(RecordingDetails details, Path file) throws IOException;

    // what an earlier run left, before the first recording is saved now
    void resume() throws IOException;

    // once every plugin of the server is enabled
    default void start() {}

    default void retryNow() {}

    // what is not stored yet, empty for a storage without uploads
    default Optional<UploadStatus> uploads() {
        return Optional.empty();
    }

    // the file where it is on this disk already
    Optional<Path> copy(RecordingDetails recording);

    // on this disk, for a replay, which may download it. Empty where it is gone
    Optional<Path> file(RecordingDetails recording) throws IOException;

    // from the store and from this disk
    void delete(RecordingDetails recording) throws IOException;

    // deletes a file that was sent somewhere else
    void deleteSent(Path file) throws IOException;

    // on the recording thread, every second
    default void checkLimits() {}

    // on a thread of its own, every hour
    void cleanUp(Instant now) throws IOException;

    @Override
    void close();
}
