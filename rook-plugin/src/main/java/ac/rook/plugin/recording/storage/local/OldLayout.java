/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.local;

import ac.rook.core.RookLogger;
import ac.rook.core.recording.file.read.RecordingEnds;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.recording.storage.layout.ObjectRecordingStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

// moves what an older Rook saved right in manual, and in automatic by its day
final class OldLayout {

    private static final String DAY = "\\d{8}";

    private final Path root;
    private final RecordingReader reader;
    private final ObjectRecordingStore store;

    OldLayout(Path root, RecordingReader reader, ObjectRecordingStore store) {
        this.root = root;
        this.reader = reader;
        this.store = store;
    }

    void move() throws IOException {
        int moved = moveFiles(root.resolve("manual"), RecordingKind.MANUAL);
        for (Path day : children(root.resolve("automatic"))) {
            if (day.getFileName().toString().matches(DAY)) {
                moved += moveFiles(day, RecordingKind.AUTOMATIC);
                if (children(day).isEmpty()) {
                    Files.deleteIfExists(day);
                }
            }
        }
        if (moved > 0) {
            RookLogger.LOG.info("Moved {} recordings into the folders of their players", moved);
        }
    }

    private int moveFiles(Path folder, RecordingKind kind) throws IOException {
        int moved = 0;
        for (Path file : children(folder)) {
            if (Files.isRegularFile(file) && file.toString().endsWith(RecordingName.EXTENSION)) {
                moved += moveFile(file, kind) ? 1 : 0;
            }
        }
        return moved;
    }

    private boolean moveFile(Path file, RecordingKind kind) {
        String name = file.getFileName().toString();
        try {
            RecordingEnds ends = reader.ends(file);
            UUID uniqueId = ends.header()
                    .map(header -> header.entries().get("player.uuid"))
                    .map(UUID::fromString)
                    .orElseThrow(() -> new IOException("it has no player name"));
            RecordingName saved =
                    RecordingName.ofFile(name).orElseThrow(() -> new IOException("invalid recording name"));
            RecordingId recording = new RecordingId(saved, kind, uniqueId);
            store.move(RecordingDetails.of(recording, Files.size(file), ends), file);
            return true;
        } catch (IOException | RuntimeException failure) {
            RookLogger.LOG.warn("Failed to move recording {}: {}", name, failure.toString());
            return false;
        }
    }

    private static List<Path> children(Path folder) throws IOException {
        try (Stream<Path> children = Files.list(folder)) {
            return new ArrayList<>(children.sorted().toList());
        } catch (NoSuchFileException missing) {
            return List.of();
        }
    }
}
