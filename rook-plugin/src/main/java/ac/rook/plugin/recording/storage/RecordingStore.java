/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage;

import ac.rook.api.recording.store.RookRecordingQuery;
import ac.rook.plugin.recording.details.RecordingDetails;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

// where the saved recordings are. Every call may block, so never on a server or a connection thread
public interface RecordingStore {

    int MAX_FOUND = RookRecordingQuery.MAX_RESULTS;

    // may be repeated for the same recording. The file stays
    void save(RecordingDetails details, Path file) throws IOException;

    // newest first, at most MAX_FOUND
    List<RecordingDetails> find(RecordingQuery query) throws IOException;

    // false where it is gone
    boolean load(RecordingDetails recording, Path target) throws IOException;

    // nothing where it is gone
    void delete(RecordingDetails recording) throws IOException;

    // writes, reads and deletes something, to fail at the start and not at the first recording
    default void check() throws IOException {}

    // what Rook does now and then, such as deleting automatic recordings older than those days. 0 deletes none
    default void cleanUp(Instant now, int days) throws IOException {}
}
