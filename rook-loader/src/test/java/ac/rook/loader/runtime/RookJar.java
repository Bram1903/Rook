/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.runtime;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

// a jar the loader takes for Rook
final class RookJar {

    private static final int FIRST_FEATURE_MAJOR = 44;

    private RookJar() {}

    static byte[] of(String name) {
        return of(name, Runtime.version().feature(), 1);
    }

    static byte[] of(String name, int java, int contract) {
        ByteArrayOutputStream jar = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(jar)) {
            entry(zip, "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\r\nRook-Contract: " + contract + "\r\n");
            entry(zip, "META-INF/services/ac.rook.boot.RookBootstrap", "");
            entry(zip, "ac/rook/name.txt", name);
            zip.putNextEntry(new ZipEntry("ac/rook/Runtime.class"));
            zip.write(ByteBuffer.allocate(8)
                    .putInt(0xCAFEBABE)
                    .putShort((short) 0)
                    .putShort((short) (java + FIRST_FEATURE_MAJOR))
                    .array());
            zip.closeEntry();
        } catch (IOException impossible) {
            throw new AssertionError(impossible);
        }
        return jar.toByteArray();
    }

    private static void entry(ZipOutputStream zip, String name, String text) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
