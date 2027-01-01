/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt.tag;

import org.jspecify.annotations.Nullable;

import java.util.Arrays;

public final class LongArrayTag implements Tag {
    private final long[] values;

    private LongArrayTag(long[] values) {
        this.values = values;
    }

    public static LongArrayTag of(long[] values) {
        return new LongArrayTag(values.clone());
    }

    public int size() {
        return values.length;
    }

    public long get(int index) {
        return values[index];
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof LongArrayTag array && Arrays.equals(array.values, values);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(values);
    }

    @Override
    public String toString() {
        return Arrays.toString(values);
    }
}
