/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.open;

import ac.rook.core.RookLogger;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.storage.RecordingStorage;
import ac.rook.plugin.recording.storage.SavedListener;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;

// saves a recording that ended, or deletes it where nothing happened in it. On the recording thread
public final class RecordingSaver {

    private final RecordingStorage storage;
    private final RecordingReader reader;
    private final DamagedRecordings damaged;

    public RecordingSaver(RecordingStorage storage, RecordingReader reader, DamagedRecordings damaged) {
        this.storage = storage;
        this.reader = reader;
        this.damaged = damaged;
    }

    // saved gets its file, and nothing where it is not saved
    public void save(ClosedRecording closed, SavedListener saved) {
        saveTo(closed, (details, file) -> storage.save(details, file, saved));
    }

    // one of an earlier run, before the storage resumes
    public void saveEarlier(ClosedRecording closed) {
        saveTo(closed, storage::saveEarlier);
    }

    private void saveTo(ClosedRecording closed, Target target) {
        Path file = closed.path();
        try {
            if (!closed.saved()) {
                Files.deleteIfExists(file);
                return;
            }
            Optional<RecordingId> recording = OpenRecordings.saved(closed);
            if (recording.isEmpty()) {
                damaged.add(file, "invalid recording name", Instant.now());
                return;
            }
            RecordingDetails details = RecordingDetails.of(recording.get(), Files.size(file), reader.ends(file));
            target.save(details, file);
        } catch (IOException | RuntimeException failure) {
            RookLogger.LOG.warn("Failed to save recording {}: {}", file.getFileName(), failure.toString());
        }
    }

    @FunctionalInterface
    private interface Target {

        void save(RecordingDetails details, Path file) throws IOException;
    }
}
