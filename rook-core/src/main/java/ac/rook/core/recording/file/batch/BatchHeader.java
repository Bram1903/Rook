/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.batch;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;

public record BatchHeader(int marks, int events, long firstEvent, long firstPayload, long firstTime, long duration) {

    public static final int MAX_EVENTS = 1 << 16;
    public static final int MAX_RAW_BYTES = 16 << 20;

    public boolean has(BatchMark mark) {
        return mark.in(marks);
    }

    public void write(ByteWriter out) {
        out.varLong(marks);
        out.varLong(events);
        out.varLong(firstEvent);
        out.varLong(firstPayload);
        out.signed(firstTime);
        out.varLong(duration);
    }

    public static BatchHeader read(ByteReader in) {
        return new BatchHeader(
                (int) in.varLong(),
                in.count(MAX_EVENTS, "events"),
                in.varLong(),
                in.varLong(),
                in.signed(),
                in.varLong());
    }
}
