/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.optional;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.sent.CoordinateCodec;
import ac.rook.protocol.codec.sent.NullableCoordinateCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import ac.rook.protocol.geometry.direction.Axis;
import org.jspecify.annotations.Nullable;

public record RequiredCodec<T>(Codec<T> codec) implements NullableCoordinateCodec<T> {

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return codec.skip(buffer, index, end);
    }

    @Override
    public T decode(Buffer buffer, int index) {
        return codec.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, @Nullable T value) {
        if (value == null) {
            throw new IllegalArgumentException("No value set for a required part");
        }
        return codec.encode(buffer, index, value);
    }

    @Override
    public @Nullable NumberedCodec<T> numbered() {
        return codec.numbered();
    }

    @Override
    public boolean readsCoordinates() {
        return codec instanceof CoordinateCodec<?>;
    }

    @Override
    public boolean present(Buffer buffer, int index) {
        return true;
    }

    @Override
    public double coordinate(Buffer buffer, int index, Axis axis) {
        return ((CoordinateCodec<?>) codec).coordinate(buffer, index, axis);
    }
}
