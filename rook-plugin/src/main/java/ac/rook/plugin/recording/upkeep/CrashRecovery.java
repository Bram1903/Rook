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
import ac.rook.core.recording.file.container.ContainerReader;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.RecordingRecovery;
import ac.rook.plugin.recording.open.DamagedRecordings;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

// goes through what a crashed server left open
final class CrashRecovery {

    private final RecordingRecovery recovery;
    private final ConfigHolder config;
    private final DamagedRecordings damaged;

    CrashRecovery(Codecs codecs, ConfigHolder config, DamagedRecordings damaged) {
        this.recovery = new RecordingRecovery(codecs);
        this.config = config;
        this.damaged = damaged;
    }

    void recover(List<Path> unclosed, Instant now, Consumer<ClosedRecording> recovered) {
        for (Path file : unclosed) {
            try {
                recover(file, recovered);
            } catch (IOException | RuntimeException failure) {
                damaged.add(file, failure.toString(), now);
            }
        }
    }

    private void recover(Path file, Consumer<ClosedRecording> recovered) throws IOException {
        if (ContainerReader.isEmpty(file)) {
            Files.delete(file);
        } else if (ContainerReader.isOutdated(file)) {
            Files.delete(file);
            RookLogger.LOG.info(
                    "Deleted unfinished recording {}: made by an older version of Rook", file.getFileName());
        } else if (ContainerReader.isNewer(file)) {
            RookLogger.LOG.warn(
                    "Not recovering unfinished recording {}: made by a newer version of Rook", file.getFileName());
        } else {
            recovered.accept(
                    recovery.recover(file, config.current().recordings().saveReasons()));
        }
    }
}
