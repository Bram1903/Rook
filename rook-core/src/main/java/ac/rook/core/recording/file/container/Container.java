/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.container;

// a file is these bytes, its version and then records: marker, kind, length, body and the CRC32C of the last three
final class Container {

    static final byte[] MAGIC = {(byte) 0x89, 'R', 'O', 'O', 'K', '\r', '\n', 0x1A}; // binary, so text mode breaks it
    static final int VERSION = 3;
    static final int FIRST_RECORD = MAGIC.length + 1;
    static final byte[] MARKER = {(byte) 0xC3, 'R', 'K', (byte) 0xB1};
    static final int CHECKSUM_BYTES = Integer.BYTES;
    static final int MAX_BODY_BYTES =
            17 << 20; // more than BatchHeader.MAX_RAW_BYTES, for a batch that does not compress

    private Container() {}
}
