/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write.batch;

import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.batch.BatchLayout;
import ac.rook.core.recording.file.batch.ColumnEncoding;
import ac.rook.core.recording.file.codec.Codec;
import lombok.Getter;

final class Column {

    private static final int MAX_WIDTH = 128;
    private static final int MIN_ROWS = 8;

    private final ByteWriter bytes = new ByteWriter();
    private final ByteWriter lengths = new ByteWriter();
    private final ByteWriter split = new ByteWriter();
    private final ByteWriter delta = new ByteWriter();
    private final ByteWriter compressed = new ByteWriter();

    @Getter
    private int schema;

    private int rows;
    private int width;

    void start(int schema) {
        this.schema = schema;
        rows = 0;
        bytes.clear();
        lengths.clear();
    }

    void add(byte[] from, int start, int length) {
        lengths.varLong(length + 1L);
        bytes.bytes(from, start, length);
        width = rows == 0 || width == length ? length : BatchLayout.VARYING;
        rows++;
    }

    void addRepeated() {
        lengths.varLong(BatchLayout.REPEATED);
        width = BatchLayout.VARYING;
        rows++;
    }

    void write(ByteWriter heads, ByteWriter bodies, Codec fast, ColumnEncodings encodings) {
        int encoding = encode(fast, encodings);
        heads.varLong(schema);
        heads.varLong(rows);
        heads.varLong(width + 1L);
        heads.unsignedByte(encoding);
        if (width == BatchLayout.VARYING) {
            heads.varLong(lengths.length());
            bodies.bytes(lengths);
        }
        heads.varLong(bytes.length());
        bodies.bytes(
                switch (encoding) {
                    case ColumnEncoding.SPLIT -> split;
                    case ColumnEncoding.DELTA -> delta;
                    default -> bytes;
                });
    }

    private int encode(Codec fast, ColumnEncodings encodings) {
        if (width <= 0 || width > MAX_WIDTH || rows < MIN_ROWS) {
            return ColumnEncoding.PLAIN;
        }
        int known = encodings.find(schema, width);
        if (known == ColumnEncodings.UNKNOWN || known == ColumnEncoding.SPLIT) {
            split.clear();
            ColumnEncoding.write(ColumnEncoding.SPLIT, bytes.array(), width, rows, split);
        }
        if (known == ColumnEncodings.UNKNOWN || known == ColumnEncoding.DELTA) {
            delta.clear();
            ColumnEncoding.write(ColumnEncoding.DELTA, bytes.array(), width, rows, delta);
        }
        if (known != ColumnEncodings.UNKNOWN) {
            return known;
        }
        int smallest = smallestEncoding(fast);
        encodings.put(schema, width, smallest);
        return smallest;
    }

    private int smallestEncoding(Codec fast) {
        int plainSize = size(bytes, fast);
        int splitSize = size(split, fast);
        int deltaSize = size(delta, fast);
        if (plainSize <= Math.min(splitSize, deltaSize)) {
            return ColumnEncoding.PLAIN;
        }
        return splitSize <= deltaSize ? ColumnEncoding.SPLIT : ColumnEncoding.DELTA;
    }

    private int size(ByteWriter encoded, Codec fast) {
        compressed.clear();
        return fast.compress(encoded.array(), encoded.length(), compressed);
    }
}
