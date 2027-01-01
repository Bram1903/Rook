/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.sent;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import org.jspecify.annotations.Nullable;

public abstract class NullableIdCodec<T> extends IdCodec<T> implements NullableCodec<T> {

    protected NullableIdCodec(NumberCodec id) {
        super(id);
    }

    @Override
    public final @Nullable T decode(Buffer buffer, int index) {
        return valueOf(number(buffer, index));
    }
}
