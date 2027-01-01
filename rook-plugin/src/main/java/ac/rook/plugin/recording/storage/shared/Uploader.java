/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.shared;

import ac.rook.core.RookLogger;
import ac.rook.core.recording.file.read.RecordingEnds;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.open.DamagedRecordings;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.RecordingStore;
import ac.rook.plugin.recording.storage.StorageListener;
import ac.rook.plugin.recording.storage.shared.copy.LocalCopies;
import ac.rook.plugin.storage.failure.StorageException;
import ac.rook.plugin.storage.failure.StorageFailure;
import ac.rook.plugin.storage.object.Sha256;
import ac.rook.plugin.storage.upload.Upload;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

// brings the recordings of this server to the storage
final class Uploader {

    private final Supplier<RecordingStore> store;
    private final LocalCopies copies;
    private final RecordingReader reader;
    private final DamagedRecordings damaged;
    private final StorageListener listener;
    // whether each one that is stored right now was deleted meanwhile
    private final Map<RecordingId, Boolean> deleted = new ConcurrentHashMap<>();

    Uploader(
            Supplier<RecordingStore> store,
            LocalCopies copies,
            RecordingReader reader,
            DamagedRecordings damaged,
            StorageListener listener) {
        this.store = store;
        this.copies = copies;
        this.reader = reader;
        this.damaged = damaged;
        this.listener = listener;
    }

    Upload of(RecordingDetails details) {
        return new RecordingUpload(details.id(), () -> store(details));
    }

    // of a run before, or in the image of a container, so the storage may have it already
    Upload ofEarlier(RecordingId recording) {
        return new RecordingUpload(recording, () -> storeEarlier(recording));
    }

    // one that was stored as the server stopped
    void reportEarlier(RecordingId recording) throws IOException {
        try {
            if (listener.stored(details(recording))) {
                copies.markReported(recording);
            }
        } catch (StorageException damaged) {
            RookLogger.LOG.warn(
                    "Failed to read recording {}: {}", recording.name().text(), damaged.toString());
            copies.markReported(recording);
        }
    }

    private void store(RecordingDetails details) throws IOException {
        RecordingId recording = details.id();
        boolean wasDeleted;
        deleted.put(recording, false);
        try {
            store.get().save(details, copies.upload(recording));
        } finally {
            wasDeleted = deleted.remove(recording);
            if (wasDeleted) {
                store.get().delete(details);
            }
        }
        if (wasDeleted) {
            return;
        }
        RookLogger.LOG.debug("Stored recording {}", details.name().text());
        boolean reported = listener.stored(details);
        try {
            if (!reported) {
                copies.markUnreported(recording);
            }
            copies.markStored(recording);
        } catch (IOException failure) { // it is stored, and the next start looks again
            RookLogger.LOG.warn(
                    "Failed to mark recording {} as stored: {}", details.name().text(), failure.toString());
        }
    }

    // before it is deleted from the storage, which may not have it yet
    void delete(RecordingId recording) {
        deleted.computeIfPresent(recording, (_, _) -> true);
    }

    private void storeEarlier(RecordingId recording) throws IOException {
        RecordingQuery named = new RecordingQuery.Named(recording.name().text());
        if (store.get().find(named).isEmpty()) {
            store(details(recording));
        } else {
            copies.markStored(recording);
        }
    }

    // fails as one that is never accepted where it is damaged
    private RecordingDetails details(RecordingId recording) throws StorageException {
        Path file = copies.upload(recording);
        try {
            RecordingEnds ends = reader.ends(file);
            if (ends.header().isEmpty()) {
                throw new StorageException(StorageFailure.NOT_ACCEPTED, "the file is not readable");
            }
            return RecordingDetails.of(recording, Files.size(file), ends).withSha256(Sha256.of(file));
        } catch (IOException | RuntimeException damage) {
            throw new StorageException(StorageFailure.NOT_ACCEPTED, damage.toString());
        }
    }

    @FunctionalInterface
    private interface Step {

        void run() throws IOException;
    }

    private final class RecordingUpload implements Upload {

        private final RecordingId recording;
        private final Step step;

        private RecordingUpload(RecordingId recording, Step step) {
            this.recording = recording;
            this.step = step;
        }

        // the size limit or somebody may have deleted it while it waited
        @Override
        public boolean run() throws IOException {
            Path file = copies.upload(recording);
            if (!Files.exists(file)) {
                return false;
            }
            if (!Files.isReadable(file)) {
                throw new StorageException(StorageFailure.NOT_ACCEPTED, "no permission to read the file");
            }
            step.run();
            return true;
        }

        @Override
        public void notAccepted(String cause) {
            damaged.add(copies.upload(recording), cause, Instant.now());
        }
    }
}
