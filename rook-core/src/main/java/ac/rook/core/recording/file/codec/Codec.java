/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.codec;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;

public interface Codec {

    int id();

    String name();

    // on one thread at a time. Returns the compressed length
    int compress(byte[] raw, int length, ByteWriter out);

    // on any thread
    byte[] decompress(ByteReader compressed, int rawLength);
}
