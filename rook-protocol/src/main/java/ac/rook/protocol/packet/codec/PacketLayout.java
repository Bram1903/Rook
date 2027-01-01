/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.field.Field;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FixedOffsets;
import ac.rook.protocol.codec.number.NumberKind;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

public final class PacketLayout {
    private final FieldCodec[] fieldCodecs;
    private final long fields;
    private final int[] fieldCodecOfField;
    private final FixedOffsets fixedOffsets;
    private final long[] fieldsAt;
    private final int[] fixedSizes;
    private final @Nullable NumberKind[] kinds;

    public PacketLayout(List<FieldCodec> fieldCodecs) {
        this.fieldCodecs = fieldCodecs.toArray(FieldCodec[]::new);
        this.fields = fieldsOf(fieldCodecs);
        this.fieldCodecOfField = new int[Long.SIZE - Long.numberOfLeadingZeros(fields)];
        this.fixedOffsets = new FixedOffsets(this.fieldCodecs);
        this.fieldsAt = new long[this.fieldCodecs.length];
        this.fixedSizes = new int[this.fieldCodecs.length];
        this.kinds = new NumberKind[this.fieldCodecs.length];

        Arrays.fill(fieldCodecOfField, -1);
        for (int position = 0; position < this.fieldCodecs.length; position++) {
            FieldCodec fieldCodec = this.fieldCodecs[position];
            long bits = fieldCodec.fields();
            fieldsAt[position] = bits;
            fixedSizes[position] = fieldCodec.fixedSize();
            kinds[position] = fieldCodec.kind();
            for (int field = 0; field < fieldCodecOfField.length; field++) {
                if ((bits & (1L << field)) != 0) {
                    fieldCodecOfField[field] = position;
                }
            }
        }
    }

    public int size() {
        return fieldCodecs.length;
    }

    public FieldCodec fieldCodec(int position) {
        return fieldCodecs[position];
    }

    public int fieldCodecOf(int field) {
        return field < fieldCodecOfField.length ? fieldCodecOfField[field] : -1;
    }

    public @Nullable FieldCodec of(Field field) {
        int position = fieldCodecOf(field.index());
        return position < 0 ? null : fieldCodecs[position];
    }

    public boolean has(Field field) {
        return (fields & field.bit()) != 0;
    }

    public long fields(int position) {
        return fieldsAt[position];
    }

    public @Nullable NumberKind kind(int position) {
        return kinds[position];
    }

    public int skip(int position, Buffer buffer, int index, int end) {
        int size = fixedSizes[position];
        if (size != Codec.NO_FIXED_SIZE) {
            return end - index >= size ? index + size : -1;
        }
        NumberKind kind = kinds[position];
        return kind != null ? kind.skip(buffer, index, end) : fieldCodecs[position].skip(buffer, index, end);
    }

    public FixedOffsets fixedOffsets() {
        return fixedOffsets;
    }

    public long fields() {
        return fields;
    }

    public int fieldCount() {
        return fieldCodecOfField.length;
    }

    private static long fieldsOf(List<FieldCodec> fieldCodecs) {
        long fields = 0;
        for (FieldCodec fieldCodec : fieldCodecs) {
            if ((fields & fieldCodec.fields()) != 0) {
                throw new IllegalArgumentException("Duplicate field in field codecs " + fieldCodecs);
            }
            fields |= fieldCodec.fields();
        }
        return fields;
    }
}
