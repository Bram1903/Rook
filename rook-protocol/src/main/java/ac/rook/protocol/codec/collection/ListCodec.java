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
import java.util.Collections;
import java.util.List;

public final class ListCodec<T> implements Codec<List<T>> {
    private final Codec<T> element;
    private final Count count;

    public ListCodec(Codec<T> element, int maxCount) {
        this.element = element;
        this.count = new Count(maxCount);
    }

    public ListCodec(Codec<T> element) {
        this(element, Integer.MAX_VALUE);
    }

    public ListCodec(Codec<T> element, Count count) {
        this.element = element;
        this.count = count;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = count.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        int elements = count.decode(buffer, index);
        for (int read = 0; read < elements && at >= 0; read++) {
            at = element.skip(buffer, at, end);
        }
        return at;
    }

    public int size(Buffer buffer, int index) {
        return count.decode(buffer, index);
    }

    public int firstElement(Buffer buffer, int index) {
        return count.skip(buffer, index, buffer.length());
    }

    @Override
    public List<T> decode(Buffer buffer, int index) {
        int elements = count.decode(buffer, index);
        int at = count.skip(buffer, index, buffer.length());
        List<T> values = new ArrayList<>();
        for (int read = 0; read < elements; read++) {
            values.add(element.decode(buffer, at));
            at = element.skip(buffer, at, buffer.length());
        }
        return Collections.unmodifiableList(values);
    }

    @Override
    public int encode(Buffer buffer, int index, List<T> value) {
        int at = count.encode(buffer, index, value.size());
        for (T next : value) {
            at = element.encode(buffer, at, next);
        }
        return at;
    }
}
