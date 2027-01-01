/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// a jar written over in place, as an upload to a running server or a rebuild under runServer does
class JarPreloaderTest {

    private static final String RESOURCE = "preloader-test.txt";

    @TempDir
    Path directory;

    static final class Loaded {}

    static final class NeverReached {}

    private Path jar() throws IOException {
        Path jar = directory.resolve("plugin.jar");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(jar))) {
            copied(out, Loaded.class);
            copied(out, NeverReached.class);
            out.putNextEntry(new ZipEntry(RESOURCE));
            out.write("read".getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }
        return jar;
    }

    private static void copied(ZipOutputStream out, Class<?> type) throws IOException {
        String entry = type.getName().replace('.', '/') + ".class";
        out.putNextEntry(new ZipEntry(entry));
        try (InputStream in = JarPreloaderTest.class.getClassLoader().getResourceAsStream(entry)) {
            in.transferTo(out);
        }
        out.closeEntry();
    }

    // Files.write truncates the file it opens rather than moving a new one into its place
    private static void writtenOverInPlace(Path jar) throws IOException {
        try (OutputStream out = Files.newOutputStream(jar)) {
            out.write(new byte[] {'n', 'o', 't', ' ', 'a', ' ', 'j', 'a', 'r'});
        }
    }

    private static URLClassLoader loaderOf(Path jar) throws IOException {
        return new URLClassLoader(new URL[] {jar.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
    }

    @Test
    void aClassNotYetReadIsLostWhenTheJarIsWrittenOver() throws Exception {
        Path jar = jar();
        try (URLClassLoader loader = loaderOf(jar)) {
            loader.loadClass(Loaded.class.getName());

            writtenOverInPlace(jar);

            assertThatThrownBy(() -> loader.loadClass(NeverReached.class.getName()))
                    .isInstanceOfAny(ClassNotFoundException.class, LinkageError.class);
        }
    }

    @Test
    void aPreloadedJarHasEveryClassWhenItIsWrittenOver() throws Exception {
        Path jar = jar();
        try (URLClassLoader loader = loaderOf(jar)) {
            Class<?> loaded = loader.loadClass(Loaded.class.getName());

            JarPreloader preloaded = JarPreloader.preload(loaded);
            writtenOverInPlace(jar);

            assertThat(preloaded.loaded()).isEqualTo(2);
            assertThat(preloaded.failed()).isZero();
            assertThat(loader.loadClass(NeverReached.class.getName()).getClassLoader())
                    .isSameAs(loader);
        }
    }
}
