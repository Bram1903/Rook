/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;

import java.util.UUID;

public final class UuidCodec implements Codec<UUID> {
    private static final int SIZE = 2 * Long.BYTES;

    @Override
    public int fixedSize() {
        return SIZE;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= SIZE ? index + SIZE : -1;
    }

    @Override
    public UUID decode(Buffer buffer, int index) {
        return new UUID(buffer.longAt(index), buffer.longAt(index + Long.BYTES));
    }

    @Override
    public int encode(Buffer buffer, int index, UUID value) {
        buffer.putLong(index, value.getMostSignificantBits());
        buffer.putLong(index + Long.BYTES, value.getLeastSignificantBits());
        return index + SIZE;
    }
}
