/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec.object;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.sent.CoordinateFieldCodec;
import ac.rook.protocol.codec.sent.NullableCoordinateCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import ac.rook.protocol.geometry.direction.Axis;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public record NullableFieldCodec<T>(NullableField<T> field, NullableCodec<T> codec) implements CoordinateFieldCodec {

    @Override
    public long fields() {
        return field.bit();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return codec.skip(buffer, index, end);
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        values.storeDecoded(field.index(), codec.decode(buffer, index), codec.numbered(), buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        T value = values.nullableAt(field);
        if (values.hasSentNumber(field.index())) {
            return Objects.requireNonNull(codec.numbered()).encodeNumber(buffer, index, values.number(field.index()));
        }
        return codec.encode(buffer, index, value);
    }

    @Override
    public @Nullable NumberedCodec<?> numbered(int field) {
        return field == this.field.index() ? codec.numbered() : null;
    }

    @Override
    public boolean readsCoordinates(int field) {
        return field == this.field.index()
                && codec instanceof NullableCoordinateCodec<?> coordinates
                && coordinates.readsCoordinates();
    }

    @Override
    public boolean present(int field, Buffer buffer, int index) {
        return ((NullableCoordinateCodec<?>) codec).present(buffer, index);
    }

    @Override
    public double coordinate(int field, Buffer buffer, int index, Axis axis) {
        return ((NullableCoordinateCodec<?>) codec).coordinate(buffer, index, axis);
    }
}
