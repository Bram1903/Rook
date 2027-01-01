/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.chunk;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.level.chunk.column.ColumnSections;
import ac.rook.protocol.world.level.chunk.column.SectionBlob;
import ac.rook.protocol.world.level.chunk.section.SectionFormat;

public final class SectionBlobFieldCodec implements FieldCodec {
    public static final int MAX_BYTES = 2_097_152;
    private static final NumberCodec LENGTH = new VarIntCodec();

    private final int field;
    private final SectionFormat format;

    public SectionBlobFieldCodec(int field, SectionFormat format) {
        this.field = field;
        this.format = format;
    }

    public SectionFormat format() {
        return format;
    }

    public static int dataStart(Buffer buffer, int index) {
        return LENGTH.skip(buffer, index, buffer.length());
    }

    @Override
    public long fields() {
        return 1L << field;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return skipBlob(buffer, index, end);
    }

    public static int skipBlob(Buffer buffer, int index, int end) {
        int at = LENGTH.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long length = LENGTH.decode(buffer, index);
        return length < 0 || length > MAX_BYTES || length > end - at ? -1 : at + (int) length;
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        int start = dataStart(buffer, index);
        values.storeObject(field, SectionBlob.copyOf(buffer, start, end));
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        Object stored = values.objectOrNull(field);
        Buffer data = new Buffer();
        int length = 0;
        if (stored instanceof SectionBlob blob) {
            data = blob.buffer();
            length = data.length();
        } else if (stored instanceof ColumnSections sections) {
            length = sections.in(format).encode(data);
        }
        return writeBlob(buffer, index, data, length);
    }

    public static int writeBlob(Buffer buffer, int index, Buffer data, int length) {
        if (length > MAX_BYTES) {
            throw new IllegalArgumentException(
                    "Expected sections of at most " + MAX_BYTES + " bytes but got " + length);
        }
        int at = LENGTH.encode(buffer, index, length);
        if (length > 0) {
            buffer.putBytes(at, data, 0, length);
        }
        return at + length;
    }
}
