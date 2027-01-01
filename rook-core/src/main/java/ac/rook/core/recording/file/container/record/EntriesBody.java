/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.container.record;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.codec.DeflateCodec;

import java.util.Map;
import java.util.SequencedMap;

// always deflate, so a list can show a recording whose zstd batches this system cannot read
public final class EntriesBody {

    private static final int MAX_BYTES = 1 << 20;

    private EntriesBody() {}

    public static ByteWriter write(Map<String, String> entries, DeflateCodec deflate) {
        ByteWriter raw = new ByteWriter();
        raw.entries(entries);
        ByteWriter body = new ByteWriter();
        body.varLong(DeflateCodec.ID);
        body.varLong(raw.length());
        deflate.compress(raw.array(), raw.length(), body);
        return body;
    }

    public static SequencedMap<String, String> read(byte[] body, DeflateCodec deflate) {
        ByteReader in = new ByteReader(body);
        if (in.varLong() != DeflateCodec.ID) {
            throw new IllegalStateException("Entries that are not deflate");
        }
        return new ByteReader(deflate.decompress(in, in.count(MAX_BYTES, "bytes of entries"))).entries();
    }
}
