/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.column;

import ac.rook.protocol.codec.Buffer;

public record SectionBlob(Buffer buffer) {
    public static SectionBlob copyOf(Buffer buffer, int start, int end) {
        byte[] bytes = new byte[end - start];
        buffer.bytesAt(start, bytes, 0, bytes.length);
        return new SectionBlob(Buffer.wrap(bytes));
    }
}
