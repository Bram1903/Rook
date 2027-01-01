/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.NumberKind;
import org.jspecify.annotations.Nullable;

public record NumberFieldCodec(int field, NumberCodec codec) implements FieldCodec {

    @Override
    public long fields() {
        return 1L << field;
    }

    @Override
    public int fixedSize() {
        return codec.fixedSize();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return codec.skip(buffer, index, end);
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        values.storeNumber(field, codec.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        return codec.encode(buffer, index, values.number(field));
    }

    @Override
    public @Nullable NumberKind kind() {
        return codec.kind();
    }
}
