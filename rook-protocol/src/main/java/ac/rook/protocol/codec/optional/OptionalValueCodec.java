/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.optional;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.Presence;
import ac.rook.protocol.codec.sent.CoordinateCodec;
import ac.rook.protocol.codec.sent.NullableCoordinateCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import ac.rook.protocol.codec.sent.OptionalNumberedCodec;
import ac.rook.protocol.geometry.direction.Axis;
import org.jspecify.annotations.Nullable;

public final class OptionalValueCodec<T> implements NullableCoordinateCodec<T> {
    private static final Presence PRESENCE = new Presence();

    private final Codec<T> codec;
    private final @Nullable NumberedCodec<T> numbered;

    public OptionalValueCodec(Codec<T> codec) {
        NumberedCodec<T> inner = codec.numbered();

        this.codec = codec;
        this.numbered = inner == null ? null : new OptionalNumberedCodec<>(inner);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return PRESENCE.skip(buffer, index, end, codec::skip);
    }

    @Override
    public @Nullable T decode(Buffer buffer, int index) {
        return PRESENCE.present(buffer, index) ? codec.decode(buffer, index + Byte.BYTES) : null;
    }

    @Override
    public int encode(Buffer buffer, int index, @Nullable T value) {
        int next = PRESENCE.encode(buffer, index, value != null);
        return value == null ? next : codec.encode(buffer, next, value);
    }

    @Override
    public @Nullable NumberedCodec<T> numbered() {
        return numbered;
    }

    @Override
    public boolean readsCoordinates() {
        return codec instanceof CoordinateCodec<?>;
    }

    @Override
    public boolean present(Buffer buffer, int index) {
        return PRESENCE.present(buffer, index);
    }

    @Override
    public double coordinate(Buffer buffer, int index, Axis axis) {
        return PRESENCE.present(buffer, index)
                ? ((CoordinateCodec<?>) codec).coordinate(buffer, index + Byte.BYTES, axis)
                : 0.0;
    }
}
