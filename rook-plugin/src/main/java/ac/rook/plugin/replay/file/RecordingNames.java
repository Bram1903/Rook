/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.file;

import ac.rook.core.RookLogger;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.saved.SavedRecordings;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

// what the command completes, as of the last read
public final class RecordingNames {

    private static final int MAX_SUGGESTIONS = 100;
    private static final long READ_EVERY = Duration.ofSeconds(30).toNanos();

    private final SavedRecordings recordings;
    private final AtomicBoolean reading = new AtomicBoolean();
    private volatile long nextRead = System.nanoTime();
    private volatile List<String> newest = List.of();

    public RecordingNames(SavedRecordings recordings) {
        this.recordings = recordings;
    }

    // called on the server thread for every key, so it never reads there
    public List<String> suggestions() {
        if (System.nanoTime() - nextRead >= 0 && reading.compareAndSet(false, true)) {
            Thread.ofVirtual().name("Rook Recording Names").start(this::read);
        }
        return newest;
    }

    private void read() {
        try {
            List<RecordingDetails> found = recordings.newest();
            Stream<String> players =
                    found.stream().map(RecordingDetails::player).distinct();
            Stream<String> names =
                    found.stream().map(recording -> recording.name().text());
            newest = Stream.concat(players.limit(MAX_SUGGESTIONS), names.limit(MAX_SUGGESTIONS))
                    .toList();
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to list recordings: {}", failure.toString());
        } finally {
            nextRead = System.nanoTime() + READ_EVERY;
            reading.set(false);
        }
    }
}
