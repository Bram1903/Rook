/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.runtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Rook.txt, which names the stored jars as sha512sum does, the one that runs first
final class StoredJars {

    private static final String FILE = "Rook.txt";
    private static final Pattern LINE = Pattern.compile("([0-9a-f]{128}) {2}([^/\\\\]+\\.jar)");

    private final Path file;

    StoredJars(Path directory) {
        this.file = directory.resolve(FILE);
    }

    List<StoredJar> read() throws IOException {
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        return Files.readAllLines(file).stream()
                .map(LINE::matcher)
                .filter(Matcher::matches)
                .map(line -> new StoredJar(line.group(2), line.group(1)))
                .toList();
    }

    // whole or not at all, also where the server stops halfway
    void write(List<StoredJar> stored) throws IOException {
        Path written = Files.createTempFile(file.getParent(), FILE, RuntimeStore.TEMPORARY_SUFFIX);
        try {
            Files.write(
                    written,
                    stored.stream().map(jar -> jar.sha512() + "  " + jar.file()).toList());
            Files.move(written, file, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(written);
        }
    }
}
