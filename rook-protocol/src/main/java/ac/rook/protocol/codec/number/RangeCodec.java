/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number;

import ac.rook.protocol.codec.Buffer;

public final class RangeCodec implements NumberCodec {
    private final NumberCodec codec;
    private final long max;

    public RangeCodec(NumberCodec codec, long max) {
        this.codec = codec;
        this.max = max;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = codec.skip(buffer, index, end);
        return next < 0 || !inRange(codec.decode(buffer, index)) ? -1 : next;
    }

    @Override
    public long decode(Buffer buffer, int index) {
        return codec.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, long value) {
        if (!inRange(value)) {
            throw new IllegalArgumentException("Expected " + 0 + " to " + max + " but got " + value);
        }
        return codec.encode(buffer, index, value);
    }

    private boolean inRange(long value) {
        return value >= 0 && value <= max;
    }
}
