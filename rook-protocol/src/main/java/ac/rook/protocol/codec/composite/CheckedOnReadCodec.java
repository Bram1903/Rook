/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.composite;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;

// the lenient codec alone measures the value, so a wrong one only fails where it is read
public final class CheckedOnReadCodec<T> implements Codec<T> {
    private final Codec<T> codec;
    private final Codec<?> lenient;

    public CheckedOnReadCodec(Codec<T> codec, Codec<?> lenient) {
        this.codec = codec;
        this.lenient = lenient;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return lenient.skip(buffer, index, end);
    }

    @Override
    public T decode(Buffer buffer, int index) {
        if (codec.skip(buffer, index, buffer.length()) < 0) {
            throw new IllegalStateException("Cannot read the value at " + index + " in this release");
        }
        return codec.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, T value) {
        return codec.encode(buffer, index, value);
    }
}
