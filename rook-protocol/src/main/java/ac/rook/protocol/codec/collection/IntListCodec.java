/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.collection;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

public final class IntListCodec implements Codec<IntList> {
    private static final NumberCodec VAR_INT = new VarIntCodec();

    private final Count count = new Count(VAR_INT, Integer.MAX_VALUE);

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = count.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        int elements = count.decode(buffer, index);
        for (int read = 0; read < elements && at >= 0; read++) {
            at = VAR_INT.skip(buffer, at, end);
        }
        return at;
    }

    @Override
    public IntList decode(Buffer buffer, int index) {
        int elements = count.decode(buffer, index);
        int at = count.skip(buffer, index, buffer.length());
        if (elements > buffer.length() - at) {
            throw new IllegalStateException("Expected at most " + (buffer.length() - at) + " ints but got " + elements);
        }
        int[] values = new int[elements];
        for (int read = 0; read < elements; read++) {
            values[read] = (int) VAR_INT.decode(buffer, at);
            at = VAR_INT.skip(buffer, at, buffer.length());
        }
        return IntList.of(values);
    }

    @Override
    public int encode(Buffer buffer, int index, IntList value) {
        int at = count.encode(buffer, index, value.size());
        for (int position = 0; position < value.size(); position++) {
            at = VAR_INT.encode(buffer, at, value.get(position));
        }
        return at;
    }
}
