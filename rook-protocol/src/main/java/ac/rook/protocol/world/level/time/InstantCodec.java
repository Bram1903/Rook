/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.time;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.signed.LongCodec;

import java.time.Instant;

public final class InstantCodec implements Codec<Instant> {
    private static final NumberCodec MILLISECONDS = new LongCodec();

    @Override
    public int fixedSize() {
        return MILLISECONDS.fixedSize();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return MILLISECONDS.skip(buffer, index, end);
    }

    @Override
    public Instant decode(Buffer buffer, int index) {
        return Instant.ofEpochMilli(MILLISECONDS.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, Instant value) {
        return MILLISECONDS.encode(buffer, index, value.toEpochMilli());
    }
}
