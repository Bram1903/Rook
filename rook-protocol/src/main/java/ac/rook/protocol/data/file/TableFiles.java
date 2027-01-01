/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.file;

import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

public final class TableFiles {
    private static final String ROOT = "protocol-data/";

    private final ClassLoader classLoader;

    public TableFiles(ClassLoader classLoader) {
        this.classLoader = classLoader;
    }

    public byte @Nullable [] pool(String name) {
        return read(ROOT + name + ".pool");
    }

    public byte @Nullable [] protocol(int number) {
        return read(ROOT + "protocols/" + number + ".protocol");
    }

    private byte @Nullable [] read(String path) {
        try (InputStream input = classLoader.getResourceAsStream(path)) {
            return input == null ? null : input.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to read " + path, exception);
        }
    }
}
