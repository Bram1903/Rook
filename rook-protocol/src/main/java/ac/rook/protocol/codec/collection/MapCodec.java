/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.collection;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MapCodec<K, V> implements Codec<Map<K, V>> {
    private final Codec<K> key;
    private final Codec<V> value;
    private final Count count;

    public MapCodec(Codec<K> key, Codec<V> value, int maxCount) {
        this.key = key;
        this.value = value;
        this.count = new Count(maxCount);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = count.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        int pairs = count.decode(buffer, index);
        for (int read = 0; read < pairs && at >= 0; read++) {
            at = key.skip(buffer, at, end);
            if (at >= 0) {
                at = value.skip(buffer, at, end);
            }
        }
        return at;
    }

    // a key sent twice keeps the value sent last, as vanilla's map does
    @Override
    public Map<K, V> decode(Buffer buffer, int index) {
        int pairs = count.decode(buffer, index);
        int at = count.skip(buffer, index, buffer.length());
        Map<K, V> entries = new LinkedHashMap<>();
        for (int read = 0; read < pairs; read++) {
            K nextKey = key.decode(buffer, at);
            at = key.skip(buffer, at, buffer.length());
            entries.put(nextKey, value.decode(buffer, at));
            at = value.skip(buffer, at, buffer.length());
        }
        return Collections.unmodifiableMap(entries);
    }

    @Override
    public int encode(Buffer buffer, int index, Map<K, V> entries) {
        int at = count.encode(buffer, index, entries.size());
        for (Map.Entry<K, V> entry : entries.entrySet()) {
            at = key.encode(buffer, at, entry.getKey());
            at = value.encode(buffer, at, entry.getValue());
        }
        return at;
    }
}
