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
import ac.rook.core.recording.save.SaveReason;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.storage.SavedListener;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

// deletes what nothing saved, once the plugins that listen had its file. They may take as long as an upload
public final class UnsavedRecordings {

    private static final int THREADS = 4;

    private final RecordingReader reader;
    private final long maxQueuedBytes;
    private final AtomicLong queuedBytes = new AtomicLong();
    private final AtomicBoolean warned = new AtomicBoolean();
    private final ExecutorService threads = Executors.newFixedThreadPool(
            THREADS, Thread.ofVirtual().name("Rook Unsaved Recordings").factory());

    public UnsavedRecordings(RecordingReader reader, long maxQueuedBytes) {
        this.reader = reader;
        this.maxQueuedBytes = maxQueuedBytes;
    }

    // once the file is complete
    public void delete(ClosedRecording closed, SavedListener listener) {
        Path file = closed.path();
        long bytes = size(file);
        if (queuedBytes.addAndGet(bytes) > maxQueuedBytes) {
            if (warned.compareAndSet(false, true)) {
                RookLogger.LOG.warn(
                        "Plugins take too long to handle unsaved recordings, so some are deleted without waiting for them");
            }
            finish(file, bytes);
            return;
        }
        try {
            threads.execute(() -> {
                try {
                    pass(closed, listener);
                } finally {
                    finish(file, bytes);
                }
            });
        } catch (RejectedExecutionException stopped) {
            finish(file, bytes);
        }
    }

    // what still waits is deleted at the next start
    public void close() {
        threads.shutdownNow();
    }

    private void pass(ClosedRecording closed, SavedListener listener) {
        Path file = closed.path();
        ClosedRecording ofPlugin =
                new ClosedRecording(file, closed.uniqueId(), closed.player(), null, SaveReason.PLUGIN);
        try {
            RecordingId recording = OpenRecordings.saved(ofPlugin).orElseThrow(() -> new IOException("renamed"));
            listener.saved(RecordingDetails.of(recording, Files.size(file), reader.ends(file)), file);
        } catch (IOException | RuntimeException failure) {
            RookLogger.LOG.warn("Failed to read recording {}: {}", file.getFileName(), failure.toString());
        }
    }

    private void finish(Path file, long bytes) {
        if (queuedBytes.addAndGet(-bytes) == 0) {
            warned.set(false);
        }
        try {
            Files.deleteIfExists(file); // a listener may have moved it
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to delete recording {}: {}", file.getFileName(), failure.toString());
        }
    }

    private static long size(Path file) {
        try {
            return Files.size(file);
        } catch (IOException gone) {
            return 0;
        }
    }
}
