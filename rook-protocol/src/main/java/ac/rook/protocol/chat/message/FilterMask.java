/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.message;

import org.jspecify.annotations.Nullable;

import java.util.BitSet;
import java.util.Locale;
import java.util.Objects;

public final class FilterMask {
    public static final FilterMask PASS_THROUGH = new FilterMask(Type.PASS_THROUGH, new BitSet());
    public static final FilterMask FULLY_FILTERED = new FilterMask(Type.FULLY_FILTERED, new BitSet());

    private final Type type;
    private final BitSet mask;

    private FilterMask(Type type, BitSet mask) {
        this.type = Objects.requireNonNull(type);
        this.mask = (BitSet) mask.clone();
    }

    public static FilterMask partiallyFiltered(BitSet mask) {
        return new FilterMask(Type.PARTIALLY_FILTERED, mask);
    }

    public Type type() {
        return type;
    }

    public BitSet mask() {
        return (BitSet) mask.clone();
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof FilterMask filter && filter.type == type && filter.mask.equals(mask);
    }

    @Override
    public int hashCode() {
        return 31 * type.hashCode() + mask.hashCode();
    }

    @Override
    public String toString() {
        return "FilterMask[" + type + ", " + mask + "]";
    }

    public enum Type {
        PASS_THROUGH,
        FULLY_FILTERED,
        PARTIALLY_FILTERED;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
