/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.sent;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.collection.Presence;
import org.jspecify.annotations.Nullable;

public final class OptionalNumberedCodec<T> implements NumberedCodec<T> {
    private static final Presence PRESENCE = new Presence();

    private final NumberedCodec<T> codec;

    public OptionalNumberedCodec(NumberedCodec<T> codec) {
        this.codec = codec;
    }

    @Override
    public long number(Buffer buffer, int index) {
        return PRESENCE.present(buffer, index) ? codec.number(buffer, index + Byte.BYTES) : NO_NUMBER;
    }

    @Override
    public int encodeNumber(Buffer buffer, int index, long number) {
        return codec.encodeNumber(buffer, PRESENCE.encode(buffer, index, true), number);
    }

    @Override
    public long numberOf(@Nullable T value) {
        return value == null ? NO_NUMBER : codec.numberOf(value);
    }

    @Override
    public @Nullable T valueOf(long number) {
        return codec.valueOf(number);
    }
}
