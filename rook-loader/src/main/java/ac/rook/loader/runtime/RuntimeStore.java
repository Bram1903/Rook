/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.runtime;

import ac.rook.jar.Sha512;
import ac.rook.loader.runtime.jar.RuntimeJar;
import ac.rook.loader.source.AvailableJar;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

// the jars on disk: the Rook that runs and the one before it. None whose hash is not the one its source gave
public final class RuntimeStore {

    static final String TEMPORARY_SUFFIX = ".tmp";

    private static final String DIRECTORY = "runtime";
    private static final int MAX_STORED = 2;
    private static final Duration MAX_DOWNLOAD_AGE = Duration.ofDays(1);

    private final Path directory;
    private final StoredJars storedJars;
    private final Consumer<String> warnings;

    RuntimeStore(Path loaderDirectory, Consumer<String> warnings) {
        this.directory = loaderDirectory.resolve(DIRECTORY);
        this.storedJars = new StoredJars(directory);
        this.warnings = warnings;
    }

    // the jar the last update chose
    public static Path current(Path loaderDirectory) throws IOException {
        Path directory = loaderDirectory.resolve(DIRECTORY);
        List<StoredJar> stored = new StoredJars(directory).read();
        if (stored.isEmpty()) {
            throw new IOException("no jar in " + directory);
        }
        return directory.resolve(stored.getFirst().file());
    }

    void open() throws IOException {
        Files.createDirectories(directory);
        deleteOldDownloads();
    }

    // the one that ran last first
    List<StoredJar> usableJars() throws IOException {
        List<StoredJar> usable = new ArrayList<>();
        for (StoredJar jar : storedJars.read()) {
            Path file = directory.resolve(jar.file());
            if (!Files.isRegularFile(file)) {
                continue;
            }
            Optional<String> problem = jar.sha512().equals(Sha512.of(file))
                    ? RuntimeJar.problem(file)
                    : Optional.of("does not match its checksum");
            if (problem.isEmpty()) {
                usable.add(jar);
            } else {
                warnings.accept(jar.file() + " " + problem.get());
            }
        }
        return usable;
    }

    StoredJar add(AvailableJar available) throws IOException {
        // a name of its own, beside a server on the same folder
        Path download = Files.createTempFile(directory, available.file(), TEMPORARY_SUFFIX);
        try {
            String sha512 = Sha512.copy(available.content().open(), Files.newOutputStream(download));
            if (!sha512.equals(available.sha512())) {
                throw new IOException(available.file() + " does not match its checksum");
            }
            Optional<String> problem = RuntimeJar.problem(download);
            if (problem.isPresent()) {
                throw new IOException(available.file() + " " + problem.get());
            }
            Files.move(download, directory.resolve(available.file()), StandardCopyOption.ATOMIC_MOVE);
            return new StoredJar(available.file(), sha512);
        } finally {
            Files.deleteIfExists(download);
        }
    }

    // the list is written last, so until then the jar before is the one that runs
    Path choose(StoredJar jar, List<StoredJar> stored) throws IOException {
        List<StoredJar> chosen = new ArrayList<>(List.of(jar));
        stored.stream()
                .filter(other -> !other.file().equals(jar.file()))
                .limit(MAX_STORED - 1)
                .forEach(chosen::add);
        List<StoredJar> listed = storedJars.read();
        if (!listed.equals(chosen)) {
            storedJars.write(chosen);
            for (StoredJar old : listed) {
                if (chosen.stream().noneMatch(other -> other.file().equals(old.file()))) {
                    delete(directory.resolve(old.file()));
                }
            }
        }
        return directory.resolve(jar.file());
    }

    // of a server that was killed. A newer one may be of another server on the same folder
    private void deleteOldDownloads() throws IOException {
        Instant oldest = Instant.now().minus(MAX_DOWNLOAD_AGE);
        try (DirectoryStream<Path> downloads = Files.newDirectoryStream(directory, "*" + TEMPORARY_SUFFIX)) {
            for (Path download : downloads) {
                if (Files.getLastModifiedTime(download).toInstant().isBefore(oldest)) {
                    delete(download);
                }
            }
        }
    }

    private void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException inUse) {
            warnings.accept("Failed to delete " + file.getFileName() + ": " + inUse.getMessage());
        }
    }
}
