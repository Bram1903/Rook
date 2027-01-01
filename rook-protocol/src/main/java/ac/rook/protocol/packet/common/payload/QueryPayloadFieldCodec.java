/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.payload;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;

public final class QueryPayloadFieldCodec implements FieldCodec {

    private static final int MAX_BYTES = 1_048_576;
    private static final int FLAG = 1;

    private final NullableField<ByteSpan> field;

    public QueryPayloadFieldCodec(NullableField<ByteSpan> field) {
        this.field = field;
    }

    @Override
    public long fields() {
        return field.bit();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index <= MAX_BYTES ? end : -1;
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        boolean known = index < end && buffer.byteAt(index) != 0;
        values.storeObject(field.index(), known ? new ByteSpan(buffer, index + FLAG, end) : null);
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        ByteSpan payload = values.nullableAt(field);
        if (payload != null && payload.length() > MAX_BYTES - FLAG) {
            throw new IllegalArgumentException(
                    "Expected a payload of at most " + (MAX_BYTES - FLAG) + " bytes but got " + payload.length());
        }
        buffer.putByte(index, payload == null ? 0 : 1);
        return payload == null ? index + FLAG : payload.copyTo(buffer, index + FLAG);
    }
}
