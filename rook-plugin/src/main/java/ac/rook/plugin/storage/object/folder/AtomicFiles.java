/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.folder;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

// puts a file in its place whole, so nobody reads half of one, not after a crash or a power loss either
public final class AtomicFiles {

    private static final String UNFINISHED = ".part";
    private static final int MAX_ATTEMPTS = 3;

    private AtomicFiles() {}

    public static void write(Path target, Write write) throws IOException {
        inFolder(target, () -> {
            Path temporary = newUnfinished(target.getParent());
            try {
                write.to(temporary);
                force(temporary);
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temporary);
            }
        });
    }

    // fails with an AtomicMoveNotSupportedException where the target is on another disk
    static void move(Path file, Path target) throws IOException {
        force(file);
        inFolder(target, () -> Files.move(file, target, StandardCopyOption.ATOMIC_MOVE));
    }

    static Path newUnfinished(Path folder) {
        return folder.resolve(UUID.randomUUID() + UNFINISHED);
    }

    static boolean unfinished(Path file) {
        return file.toString().endsWith(UNFINISHED);
    }

    // again where another server deleted the folder just then, since it was empty
    private static void inFolder(Path target, Step step) throws IOException {
        for (int attempt = 1; ; attempt++) {
            Files.createDirectories(target.getParent());
            try {
                step.run();
                return;
            } catch (NoSuchFileException folderDeleted) {
                if (attempt == MAX_ATTEMPTS || Files.isDirectory(target.getParent())) {
                    throw folderDeleted;
                }
            }
        }
    }

    private static void force(Path file) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
    }

    @FunctionalInterface
    public interface Write {

        void to(Path file) throws IOException;
    }

    @FunctionalInterface
    private interface Step {

        void run() throws IOException;
    }
}
