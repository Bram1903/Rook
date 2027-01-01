/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

// a jar replaced on disk while the server runs loses every class not loaded yet, so all are loaded at startup
@Getter
public final class JarPreloader {

    private static final String CLASS_SUFFIX = ".class";
    private static final String META_INF = "META-INF/";

    @Getter(AccessLevel.NONE)
    private final ClassLoader loader;

    private int loaded;
    private int failed;

    private JarPreloader(ClassLoader loader) {
        this.loader = loader;
    }

    public static JarPreloader preload(Class<?> type) {
        JarPreloader preloader = new JarPreloader(type.getClassLoader());
        Path jar = jarOf(type);
        if (jar != null) {
            preloader.loadClasses(jar);
        }
        return preloader;
    }

    private void loadClasses(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            zip.stream().map(ZipEntry::getName).filter(JarPreloader::isClass).forEach(this::loadClass);
        } catch (IOException unreadable) {
            RookLogger.LOG.warn("Failed to preload {}: {}", jar.getFileName(), unreadable.toString());
        }
    }

    // fails for the optional parts of a library, whose own dependency the server does not have
    private void loadClass(String entry) {
        String name = entry.substring(0, entry.length() - CLASS_SUFFIX.length()).replace('/', '.');
        try {
            Class.forName(name, false, loader);
            loaded++;
        } catch (ClassNotFoundException | LinkageError failure) {
            failed++;
        }
    }

    private static boolean isClass(String entry) {
        return entry.endsWith(CLASS_SUFFIX) && !entry.startsWith(META_INF);
    }

    // null where the classes come from a folder, as in a test
    private static @Nullable Path jarOf(Class<?> type) {
        CodeSource source = type.getProtectionDomain().getCodeSource();
        if (source == null || source.getLocation() == null) {
            return null;
        }
        try {
            Path path = Path.of(source.getLocation().toURI());
            return Files.isRegularFile(path) ? path : null;
        } catch (URISyntaxException | IllegalArgumentException failure) {
            return null;
        }
    }
}
