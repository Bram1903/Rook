/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.upkeep;

import ac.rook.core.RookLogger;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.session.Recordings;
import ac.rook.plugin.recording.RecordingThread;
import ac.rook.plugin.recording.open.RecordingSaver;
import ac.rook.plugin.recording.open.WorkFolder;
import ac.rook.plugin.recording.storage.RecordingStorage;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

// what happens to the recordings beside recording: recovering, limits and deleting
public final class RecordingUpkeep {

    private static final Duration CLEAN_UP = Duration.ofHours(1);

    private final ConfigHolder config;
    private final WorkFolder work;
    private final RecordingStorage storage;
    private final RecordingSaver saver;

    public RecordingUpkeep(ConfigHolder config, WorkFolder work, RecordingStorage storage, RecordingSaver saver) {
        this.config = config;
        this.work = work;
        this.storage = storage;
        this.saver = saver;
    }

    public void start(RecordingThread thread, Recordings recordings, List<Path> unclosed, Codecs codecs) {
        thread.everySecond(() -> {
            recordings.checkLimits(work.freeBytes());
            if (work.exclusive()) {
                storage.checkLimits();
            }
        });
        if (work.exclusive()) {
            CrashRecovery recovery = new CrashRecovery(codecs, config, work.damaged());
            thread.execute(() -> recovery.recover(unclosed, Instant.now(), saver::saveEarlier));
            thread.execute(this::resume);
            thread.every(firstCleanUp(), CLEAN_UP, this::cleanUp);
        }
    }

    private void resume() {
        try {
            storage.resume();
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to read the recordings: {}", failure.toString());
        }
    }

    // the servers of a network often start together
    private Duration firstCleanUp() {
        return storage.shared()
                ? Duration.ofSeconds(ThreadLocalRandom.current().nextLong(CLEAN_UP.toSeconds()))
                : Duration.ZERO;
    }

    private void cleanUp() {
        Instant now = Instant.now();
        int days = config.current().recordings().deleteAfterDays();
        try {
            if (days > 0) {
                work.damaged().deleteOlderThan(now.minus(Duration.ofDays(days)));
            }
            storage.cleanUp(now);
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to clean up the recordings: {}", failure.toString());
        }
    }
}
