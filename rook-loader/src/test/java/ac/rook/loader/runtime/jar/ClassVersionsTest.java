/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.runtime.jar;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class ClassVersionsTest {

    private static final int FIRST_FEATURE_MAJOR = 44;

    @TempDir
    Path directory;

    @Test
    void aRuntimeCompiledForThisJvmIsLoadable() throws IOException {
        assertThat(ClassVersions.loadable(jarOf(Runtime.version().feature()))).isTrue();
    }

    @Test
    void aRuntimeCompiledForANewerJvmIsKeptBack() throws IOException {
        assertThat(ClassVersions.loadable(jarOf(Runtime.version().feature() + 1)))
                .isFalse();
    }

    @Test
    void aRuntimeWhoseLaterClassNeedsANewerJvmIsKeptBack() throws IOException {
        Path jar = directory.resolve("mixed.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            classEntry(zip, "ac/rook/libs/Old.class", 8);
            classEntry(zip, "ac/rook/Runtime.class", Runtime.version().feature() + 1);
        }

        assertThat(ClassVersions.loadable(jar)).isFalse();
    }

    private static void classEntry(ZipOutputStream zip, String name, int feature) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        DataOutputStream out = new DataOutputStream(zip);
        out.writeInt(0xCAFEBABE);
        out.writeShort(0);
        out.writeShort(feature + FIRST_FEATURE_MAJOR);
        out.flush();
        zip.closeEntry();
    }

    private Path jarOf(int feature) throws IOException {
        Path jar = directory.resolve("runtime-" + feature + ".jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            zip.putNextEntry(new ZipEntry("META-INF/MANIFEST.MF"));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("ac/rook/Runtime.class"));
            DataOutputStream out = new DataOutputStream(zip);
            out.writeInt(0xCAFEBABE);
            out.writeShort(0);
            out.writeShort(feature + FIRST_FEATURE_MAJOR);
            out.flush();
            zip.closeEntry();
        }
        return jar;
    }
}
