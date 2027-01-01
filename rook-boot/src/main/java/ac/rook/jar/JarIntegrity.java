/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.jar;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

// the checksum is the comment of the zip file: 2 bytes for its length, then the SHA-512 of everything before it
public final class JarIntegrity {
    private static final int CHECKSUM_LENGTH = 128;
    private static final int COMMENT_LENGTH_SIZE = 2;

    private JarIntegrity() {}

    public static void verify(Path jar) {
        boolean intact;
        try {
            intact = isIntact(jar);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read " + jar.getFileName() + ": " + e.getMessage(), e);
        }
        if (!intact) {
            throw new IllegalStateException(jar.getFileName() + " has been tampered with, likely by malware");
        }
    }

    public static boolean isIntact(Path jar) throws IOException {
        byte[] file = Files.readAllBytes(jar);
        int end = file.length - CHECKSUM_LENGTH;
        return end > 0 && Arrays.equals(checksum(file, end), Arrays.copyOfRange(file, end, file.length));
    }

    public static void addChecksum(Path jar) throws IOException {
        byte[] file = Files.readAllBytes(jar);
        int end = file.length;
        file[end - COMMENT_LENGTH_SIZE] = (byte) CHECKSUM_LENGTH;
        byte[] result = Arrays.copyOf(file, end + CHECKSUM_LENGTH);
        System.arraycopy(checksum(file, end), 0, result, end, CHECKSUM_LENGTH);
        Files.write(jar, result);
    }

    private static byte[] checksum(byte[] file, int length) throws IOException {
        return Sha512.copy(new ByteArrayInputStream(file, 0, length), OutputStream.nullOutputStream())
                .getBytes(StandardCharsets.US_ASCII);
    }
}
