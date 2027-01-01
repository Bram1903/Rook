/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.runtime;

import ac.rook.loader.source.AvailableJar;
import ac.rook.loader.source.RookSource;
import ac.rook.platform.Fallback;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class RuntimeUpdate {

    private final RuntimeStore store;
    private final Consumer<String> warnings;

    public RuntimeUpdate(Path loaderDirectory, Consumer<String> warnings) {
        this.store = new RuntimeStore(loaderDirectory, warnings);
        this.warnings = warnings;
    }

    // the jar to run
    public Path run(List<RookSource> sources) throws IOException {
        store.open();
        List<StoredJar> stored = store.usableJars();
        try {
            return new Fallback<>(sources).request(source -> store.choose(find(source, stored), stored));
        } catch (IOException problem) {
            if (stored.isEmpty()) {
                throw problem;
            }
            StoredJar last = stored.getFirst();
            warnings.accept("Failed to update: " + problem.getMessage() + ", running " + last.file());
            return store.choose(last, stored);
        }
    }

    // a jar that is stored is not downloaded again
    private StoredJar find(RookSource source, List<StoredJar> stored) throws IOException {
        Optional<StoredJar> known = source.knownFile()
                .flatMap(file -> first(stored, jar -> jar.file().equals(file)));
        if (known.isPresent()) {
            return known.get();
        }
        AvailableJar available = source.find();
        Optional<StoredJar> same = first(stored, jar -> jar.sha512().equals(available.sha512()));
        return same.isPresent() ? same.get() : store.add(available);
    }

    private static Optional<StoredJar> first(List<StoredJar> stored, Predicate<StoredJar> condition) {
        return stored.stream().filter(condition).findFirst();
    }
}
