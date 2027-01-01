/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number.variable;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.NumberKind;

public final class VarIntCodec implements NumberCodec {
    private final VariableLengthNumber number = new VariableLengthNumber(5);

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return number.skip(buffer, index, end);
    }

    @Override
    public long decode(Buffer buffer, int index) {
        return (int) number.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, long value) {
        return number.encode(buffer, index, value & 0xFFFFFFFFL);
    }

    @Override
    public NumberKind kind() {
        return NumberKind.VAR_INT;
    }
}
