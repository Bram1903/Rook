/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.jar;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JarIntegrityTest {
    @TempDir
    Path directory;

    private Path jar;

    @BeforeEach
    void createJar() throws IOException {
        jar = directory.resolve("Rook.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry("ac/rook/Main.class"));
            out.write(new byte[] {1, 2, 3});
        }
        assertThat(JarIntegrity.isIntact(jar)).isFalse();
        JarIntegrity.addChecksum(jar);
    }

    @Test
    void aBuiltJarIsIntactAndReadable() throws IOException {
        assertThat(JarIntegrity.isIntact(jar)).isTrue();
        assertThatCode(() -> JarIntegrity.verify(jar)).doesNotThrowAnyException();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            assertThat(zip.getInputStream(zip.getEntry("ac/rook/Main.class")).readAllBytes())
                    .containsExactly(1, 2, 3);
        }
    }

    @Test
    void anAddedOrReplacedClassFails() throws IOException {
        byte[] built = Files.readAllBytes(jar);
        for (String name : new String[] {"other/Added.class", "ac/rook/Main.class"}) {
            Files.write(jar, built);
            try (FileSystem files = FileSystems.newFileSystem(jar)) {
                Path target = files.getPath(name);
                if (target.getParent() != null) {
                    Files.createDirectories(target.getParent());
                }
                Files.write(target, new byte[] {4});
            }
            assertThat(JarIntegrity.isIntact(jar)).as(name).isFalse();
        }
        assertThatThrownBy(() -> JarIntegrity.verify(jar))
                .hasMessage("Rook.jar has been tampered with, likely by malware");
    }

    @Test
    void everyChangedByteFails() throws IOException {
        byte[] built = Files.readAllBytes(jar);
        for (int index = 0; index < built.length; index++) {
            byte[] changed = built.clone();
            changed[index] ^= 1;
            Files.write(jar, changed);
            assertThat(JarIntegrity.isIntact(jar)).as("byte %s", index).isFalse();
        }
    }
}
