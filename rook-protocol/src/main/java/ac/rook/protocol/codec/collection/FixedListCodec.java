/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.collection;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;

import java.util.ArrayList;
import java.util.List;

public final class FixedListCodec<T> implements Codec<List<T>> {
    private final Codec<T> element;
    private final int count;

    public FixedListCodec(Codec<T> element, int count) {
        this.element = element;
        this.count = count;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = index;
        for (int read = 0; read < count && at >= 0; read++) {
            at = element.skip(buffer, at, end);
        }
        return at;
    }

    @Override
    public List<T> decode(Buffer buffer, int index) {
        List<T> values = new ArrayList<>(count);
        int at = index;
        for (int read = 0; read < count; read++) {
            values.add(element.decode(buffer, at));
            at = element.skip(buffer, at, buffer.length());
        }
        return List.copyOf(values);
    }

    @Override
    public int encode(Buffer buffer, int index, List<T> value) {
        if (value.size() != count) {
            throw new IllegalArgumentException("Expected a list of " + count + " elements but got " + value.size());
        }
        int at = index;
        for (T next : value) {
            at = element.encode(buffer, at, next);
        }
        return at;
    }
}
