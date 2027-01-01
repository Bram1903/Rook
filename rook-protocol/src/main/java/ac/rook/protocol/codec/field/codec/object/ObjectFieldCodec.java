/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec.object;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.sent.CoordinateCodec;
import ac.rook.protocol.codec.sent.CoordinateFieldCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import ac.rook.protocol.geometry.direction.Axis;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public record ObjectFieldCodec<T>(int field, Codec<T> codec) implements CoordinateFieldCodec {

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
        values.storeObject(field, codec.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        if (values.hasSentNumber(field)) {
            return Objects.requireNonNull(codec.numbered()).encodeNumber(buffer, index, values.number(field));
        }
        @SuppressWarnings("unchecked")
        T value = (T) values.object(field);
        return codec.encode(buffer, index, value);
    }

    @Override
    public @Nullable NumberedCodec<?> numbered(int field) {
        return field == this.field ? codec.numbered() : null;
    }

    @Override
    public boolean readsCoordinates(int field) {
        return field == this.field && codec instanceof CoordinateCodec<?>;
    }

    @Override
    public boolean present(int field, Buffer buffer, int index) {
        return true;
    }

    @Override
    public double coordinate(int field, Buffer buffer, int index, Axis axis) {
        return ((CoordinateCodec<?>) codec).coordinate(buffer, index, axis);
    }
}
