/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt.tag;

import org.jspecify.annotations.Nullable;

import java.util.Arrays;

public final class IntArrayTag implements Tag {
    private final int[] values;

    private IntArrayTag(int[] values) {
        this.values = values;
    }

    public static IntArrayTag of(int[] values) {
        return new IntArrayTag(values.clone());
    }

    public int size() {
        return values.length;
    }

    public int get(int index) {
        return values[index];
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof IntArrayTag array && Arrays.equals(array.values, values);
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
