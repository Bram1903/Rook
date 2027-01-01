/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.read.batch;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.file.batch.BatchLayout;
import ac.rook.core.recording.file.batch.ColumnEncoding;
import org.jspecify.annotations.Nullable;

final class StoredColumn {

    private final int width;
    private final @Nullable ByteReader lengths;
    private final ByteReader bytes;

    private StoredColumn(int width, @Nullable ByteReader lengths, ByteReader bytes) {
        this.width = width;
        this.lengths = lengths;
        this.bytes = bytes;
    }

    @Nullable
    ByteReader next() {
        if (lengths == null) {
            return bytes.part(width);
        }
        long length = lengths.varLong();
        return length == BatchLayout.REPEATED ? null : bytes.part(length - 1);
    }

    record Head(int schema, int rows, int width, int encoding, long lengths, long bytes) {

        static Head read(ByteReader in, int events) {
            int schema = (int) in.varLong();
            int rows = in.count(events, "rows");
            int width = in.count(Integer.MAX_VALUE, "as a width") - 1;
            int encoding = in.unsignedByte();
            return new Head(
                    schema, rows, width, encoding, width == BatchLayout.VARYING ? in.varLong() : 0, in.varLong());
        }

        StoredColumn read(ByteReader in) {
            ByteReader rowLengths = width == BatchLayout.VARYING ? in.part(lengths) : null;
            ByteReader values = in.part(bytes);
            if (encoding == ColumnEncoding.PLAIN) {
                return new StoredColumn(width, rowLengths, values);
            }
            if (width == BatchLayout.VARYING || encoding > ColumnEncoding.DELTA || (long) width * rows != bytes) {
                throw new IllegalStateException("A column of encoding " + encoding + " with " + bytes + " bytes");
            }
            byte[] plain = ColumnEncoding.read(encoding, values.array(), values.position(), width, rows);
            return new StoredColumn(width, null, new ByteReader(plain));
        }
    }
}
