/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.batch;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;

import java.util.ArrayList;
import java.util.List;

public final class BatchIndex {

    private static final int MAX_BATCHES = 1 << 18;

    private final ByteWriter batches = new ByteWriter();
    private int count;
    private long previousStart;

    public void add(long start, BatchHeader header) {
        batches.varLong(start - previousStart);
        header.write(batches);
        previousStart = start;
        count++;
    }

    public ByteWriter body() {
        ByteWriter body = new ByteWriter();
        body.varLong(count);
        body.bytes(batches);
        return body;
    }

    public static List<IndexedBatch> read(byte[] body) {
        ByteReader in = new ByteReader(body);
        int count = in.count(MAX_BATCHES, "batches");
        List<IndexedBatch> batches = new ArrayList<>();
        long start = 0;
        for (int index = 0; index < count; index++) {
            start += in.varLong();
            batches.add(new IndexedBatch(start, BatchHeader.read(in)));
        }
        return batches;
    }
}
