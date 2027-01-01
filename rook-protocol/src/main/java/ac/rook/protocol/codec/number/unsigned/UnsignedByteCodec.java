/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number.unsigned;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.FixedSizeCodec;
import ac.rook.protocol.codec.number.NumberKind;

public final class UnsignedByteCodec extends FixedSizeCodec {

    public UnsignedByteCodec() {
        super(Byte.BYTES, NumberKind.UNSIGNED_BYTE);
    }

    @Override
    public long decode(Buffer buffer, int index) {
        return buffer.byteAt(index) & 0xFF;
    }

    @Override
    protected void put(Buffer buffer, int index, long value) {
        buffer.putByte(index, (int) value);
    }
}
