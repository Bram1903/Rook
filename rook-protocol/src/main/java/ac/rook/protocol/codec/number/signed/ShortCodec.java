/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number.signed;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.FixedSizeCodec;
import ac.rook.protocol.codec.number.NumberKind;

public final class ShortCodec extends FixedSizeCodec {

    public ShortCodec() {
        super(Short.BYTES, NumberKind.SHORT);
    }

    @Override
    public long decode(Buffer buffer, int index) {
        return buffer.shortAt(index);
    }

    @Override
    protected void put(Buffer buffer, int index, long value) {
        buffer.putShort(index, (int) value);
    }
}
