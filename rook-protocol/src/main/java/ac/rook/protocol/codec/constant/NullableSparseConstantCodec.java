/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.constant;

import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.sent.NullableIdCodec;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class NullableSparseConstantCodec<T> extends NullableIdCodec<T> {

    private final int[] ids;
    private final List<T> constants;

    public NullableSparseConstantCodec(NumberCodec id, Map<Integer, T> byId) {
        super(id);
        Map<Integer, T> sorted = new TreeMap<>(byId);

        this.ids = sorted.keySet().stream().mapToInt(Integer::intValue).toArray();
        this.constants = List.copyOf(sorted.values());
    }

    @Override
    protected long idOf(T value) {
        int position = constants.indexOf(value);
        return position < 0 ? NO_NUMBER : ids[position];
    }

    @Override
    public @Nullable T valueOf(long number) {
        if (number < Integer.MIN_VALUE || number > Integer.MAX_VALUE) {
            return null;
        }
        int position = Arrays.binarySearch(ids, (int) number);
        return position < 0 ? null : constants.get(position);
    }
}
