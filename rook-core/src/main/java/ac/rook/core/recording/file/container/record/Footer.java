/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.container.record;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;

// the last record of a file: where its index and its summary start
public record Footer(long index, long summary) {

    public static final int BYTES = 2 * Long.BYTES;

    public ByteWriter body() {
        ByteWriter body = new ByteWriter();
        body.fixedLong(index);
        body.fixedLong(summary);
        return body;
    }

    public static Footer read(byte[] body) {
        ByteReader in = new ByteReader(body);
        return new Footer(in.fixedLong(), in.fixedLong());
    }
}
