/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number;

import ac.rook.protocol.codec.Buffer;

public final class BooleanCodec extends FixedSizeCodec {

    public BooleanCodec() {
        super(Byte.BYTES, NumberKind.BOOLEAN);
    }

    @Override
    public long decode(Buffer buffer, int index) {
        return buffer.byteAt(index) == 0 ? 0 : 1;
    }

    @Override
    protected void put(Buffer buffer, int index, long value) {
        buffer.putByte(index, value == 0 ? 0 : 1);
    }
}
