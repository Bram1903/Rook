/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.optional;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import org.jspecify.annotations.Nullable;

public final class OptionalIntCodec implements NullableCodec<Integer> {
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final int ABSENT = 0;

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return VAR_INT.skip(buffer, index, end);
    }

    @Override
    public @Nullable Integer decode(Buffer buffer, int index) {
        int sent = (int) VAR_INT.decode(buffer, index);
        return sent == ABSENT ? null : sent - 1;
    }

    @Override
    public int encode(Buffer buffer, int index, @Nullable Integer value) {
        return VAR_INT.encode(buffer, index, value == null ? ABSENT : value + 1);
    }
}
