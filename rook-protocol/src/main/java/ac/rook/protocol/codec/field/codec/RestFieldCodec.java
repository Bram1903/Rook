/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;

public final class RestFieldCodec implements FieldCodec {

    private final ObjectField<ByteSpan> field;

    public RestFieldCodec(ObjectField<ByteSpan> field) {
        this.field = field;
    }

    @Override
    public long fields() {
        return field.bit();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end;
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        values.storeObject(field.index(), new ByteSpan(buffer, index, end));
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        return values.objectAt(field).copyTo(buffer, index);
    }
}
