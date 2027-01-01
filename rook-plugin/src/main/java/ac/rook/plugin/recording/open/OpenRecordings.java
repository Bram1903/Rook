/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.open;

import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

// the files of the recordings that still run, or did when the server crashed
public final class OpenRecordings {

    private final Path folder;

    public OpenRecordings(Path root) {
        this.folder = root.resolve("open");
    }

    // how a closed one is saved. Empty for a file somebody renamed
    public static Optional<RecordingId> saved(ClosedRecording closed) {
        String open = RecordingName.withoutExtension(closed.path().getFileName().toString());
        RecordingKind kind =
                closed.request() != null || closed.reason() == null ? RecordingKind.MANUAL : RecordingKind.AUTOMATIC;
        return RecordingName.of(RecordingName.saved(open, closed.word()))
                .map(name -> new RecordingId(name, kind, closed.uniqueId()));
    }

    Path file(Instant start, String player, String id) {
        return folder.resolve(RecordingName.open(start, player, id) + RecordingName.EXTENSION);
    }

    // called before the first recording starts, or that one would be in the list
    public List<Path> unclosed() throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(file -> file.toString().endsWith(RecordingName.EXTENSION))
                    .sorted()
                    .toList();
        }
    }
}
