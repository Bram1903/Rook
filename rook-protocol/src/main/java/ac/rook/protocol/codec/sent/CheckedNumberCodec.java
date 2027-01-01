/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.sent;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;

public final class CheckedNumberCodec implements NumberCodec {
    private final NumberCodec codec;

    public CheckedNumberCodec(NumberCodec codec) {
        this.codec = codec;
    }

    @Override
    public int fixedSize() {
        return codec.fixedSize();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return codec.skip(buffer, index, end);
    }

    @Override
    public long decode(Buffer buffer, int index) {
        return codec.decode(buffer, index);
    }

    // a number the form cannot hold would read back as another
    @Override
    public int encode(Buffer buffer, int index, long value) {
        int next = codec.encode(buffer, index, value);
        long written = codec.decode(buffer, index);
        if (written != value) {
            throw new IllegalArgumentException("Cannot fit " + value + " in the field, it would send " + written);
        }
        return next;
    }
}
