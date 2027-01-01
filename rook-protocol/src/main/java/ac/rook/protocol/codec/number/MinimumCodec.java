/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number;

import ac.rook.protocol.codec.Buffer;

public final class MinimumCodec implements NumberCodec {
    private final NumberCodec codec;
    private final long minimum;

    public MinimumCodec(NumberCodec codec, long minimum) {
        this.codec = codec;
        this.minimum = minimum;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = codec.skip(buffer, index, end);
        return next < 0 || codec.decode(buffer, index) < minimum ? -1 : next;
    }

    @Override
    public long decode(Buffer buffer, int index) {
        return codec.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, long value) {
        if (value < minimum) {
            throw new IllegalArgumentException("Expected " + minimum + " or more but got " + value);
        }
        return codec.encode(buffer, index, value);
    }
}
