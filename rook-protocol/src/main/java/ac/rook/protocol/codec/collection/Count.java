/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.collection;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

public final class Count {
    private final NumberCodec codec;
    private final int max;
    private final boolean negativeIsNone;

    Count(int max) {
        this(new VarIntCodec(), max);
    }

    public Count(NumberCodec codec, int max) {
        this(codec, max, false);
    }

    private Count(NumberCodec codec, int max, boolean negativeIsNone) {
        this.codec = codec;
        this.max = max;
        this.negativeIsNone = negativeIsNone;
    }

    public static Count any() {
        return new Count(Integer.MAX_VALUE);
    }

    public static Count negativeIsNone() {
        return new Count(new VarIntCodec(), Integer.MAX_VALUE, true);
    }

    public int skip(Buffer buffer, int index, int end) {
        int at = codec.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long count = codec.decode(buffer, index);
        if (count < 0) {
            return negativeIsNone ? at : -1;
        }
        // no element is smaller than a byte
        return count > max || count > end - at ? -1 : at;
    }

    public int decode(Buffer buffer, int index) {
        return (int) Math.max(0, codec.decode(buffer, index));
    }

    public int encode(Buffer buffer, int index, int count) {
        if (count > max) {
            throw new IllegalArgumentException("Expected at most " + max + " elements but got " + count);
        }
        return codec.encode(buffer, index, count);
    }
}
