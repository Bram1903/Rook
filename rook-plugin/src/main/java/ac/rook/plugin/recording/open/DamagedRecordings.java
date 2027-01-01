/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.open;

import ac.rook.core.RookLogger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

// what cannot be saved, for somebody to look at until it is deleted by its age
public final class DamagedRecordings {

    private final Path folder;

    public DamagedRecordings(Path root) {
        this.folder = root.resolve("damaged");
    }

    public void add(Path file, String cause, Instant now) {
        try {
            Path target = Files.createDirectories(folder).resolve(file.getFileName());
            Files.move(file, target, StandardCopyOption.REPLACE_EXISTING);
            Files.setLastModifiedTime(target, FileTime.from(now));
            RookLogger.LOG.warn("Moved recording {} to damaged: {}", file.getFileName(), cause);
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to move recording {}: {}", file.getFileName(), failure.toString());
        }
    }

    public void deleteOlderThan(Instant oldest) throws IOException {
        for (Path file : files()) {
            if (Files.getLastModifiedTime(file).toInstant().isBefore(oldest)) {
                Files.deleteIfExists(file);
            }
        }
    }

    private List<Path> files() throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.toList();
        } catch (NoSuchFileException none) {
            return List.of();
        }
    }
}
