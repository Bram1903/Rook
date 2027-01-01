/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.runtime.jar;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

public final class RuntimeJar {

    // the ac.rook.boot this loader starts a Rook through, which goes up once an older loader can no longer do it
    private static final int CONTRACT = 1;
    private static final String CONTRACT_ATTRIBUTE = "Rook-Contract";
    private static final String BOOTSTRAP = "META-INF/services/ac.rook.boot.RookBootstrap";
    private static final String LOADER_RELEASES = "https://github.com/Bram1903/Rook/releases";

    private RuntimeJar() {}

    // why this server cannot run the jar, empty where it can
    public static Optional<String> problem(Path jar) {
        try {
            int contract = contract(jar);
            if (contract > CONTRACT) {
                return Optional.of("needs a newer RookLoader (" + LOADER_RELEASES + ")");
            }
            if (contract < CONTRACT) {
                return Optional.of("is not a Rook jar");
            }
            return ClassVersions.loadable(jar) ? Optional.empty() : Optional.of("needs a newer Java version");
        } catch (IOException unreadable) {
            return Optional.of("could not be read: " + unreadable.getMessage());
        }
    }

    // 0 for a jar that is no Rook
    private static int contract(Path jar) throws IOException {
        try (JarFile file = new JarFile(jar.toFile())) {
            Manifest manifest = file.getManifest();
            if (manifest == null || file.getEntry(BOOTSTRAP) == null) {
                return 0;
            }
            String contract = manifest.getMainAttributes().getValue(CONTRACT_ATTRIBUTE);
            return contract == null ? 0 : Integer.parseInt(contract);
        } catch (NumberFormatException noNumber) {
            return 0;
        }
    }
}
