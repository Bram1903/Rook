/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.source;

import ac.rook.jar.Sha512;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.stream.Stream;

// a folder a developer puts a build in
public final class LocalSource implements RookSource {

    private static final String JAR = ".jar";
    private static final int HASH_CHARS = 8;

    private final Path directory;

    public LocalSource(Path directory) {
        this.directory = directory;
    }

    @Override
    public AvailableJar find() throws IOException {
        Files.createDirectories(directory);
        Path newest = null;
        FileTime changed = null;
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.sorted().toList()) {
                if (!Files.isRegularFile(file) || !file.getFileName().toString().endsWith(JAR)) {
                    continue;
                }
                FileTime time = Files.getLastModifiedTime(file);
                if (changed == null || time.compareTo(changed) > 0) {
                    newest = file;
                    changed = time;
                }
            }
        }
        if (newest == null) {
            throw new IOException("no jar in " + directory);
        }
        Path jar = newest;
        String sha512 = Sha512.of(jar);
        return new AvailableJar(fileName(jar, sha512), sha512, () -> Files.newInputStream(jar));
    }

    // with its hash, since a developer's builds share one name
    private static String fileName(Path jar, String sha512) {
        String name = jar.getFileName().toString();
        return name.substring(0, name.length() - JAR.length()) + "-" + sha512.substring(0, HASH_CHARS) + JAR;
    }
}
