/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.sent;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;

public abstract class KnownIdCodec<T> extends IdCodec<T> implements Codec<T> {

    protected KnownIdCodec(NumberCodec id) {
        super(id);
    }

    @Override
    public final int skip(Buffer buffer, int index, int end) {
        int next = super.skip(buffer, index, end);
        return next < 0 || valueOf(number(buffer, index)) == null ? -1 : next;
    }

    @Override
    public final T decode(Buffer buffer, int index) {
        T value = valueOf(number(buffer, index));
        if (value == null) {
            throw new IllegalStateException("Unknown id " + number(buffer, index));
        }
        return value;
    }
}
