/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.constant;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.sent.CheckedNumberCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class ConstantSetCodec<T> implements Codec<Set<T>>, NumberedCodec<Set<T>> {
    private static final int MAX_CONSTANTS = 12;

    private final NumberCodec bits;
    private final NumberCodec checked;
    private final List<@Nullable T> constants;
    private final int knownBits;
    private final @Nullable Set<T>[] setsByBits;

    @SuppressWarnings("unchecked")
    public ConstantSetCodec(NumberCodec bits, List<? extends @Nullable T> constants) {
        if (constants.size() > MAX_CONSTANTS) {
            throw new IllegalArgumentException(
                    "Cannot make every set of " + constants.size() + " constants, " + MAX_CONSTANTS + " at most");
        }
        this.bits = bits;
        this.checked = new CheckedNumberCodec(bits);
        this.constants = Collections.unmodifiableList(new ArrayList<@Nullable T>(constants));
        this.knownBits = knownBits(this.constants);
        this.setsByBits = (@Nullable Set<T>[]) new Set<?>[1 << constants.size()];
    }

    private static int knownBits(List<?> constants) {
        int known = 0;
        for (int bit = 0; bit < constants.size(); bit++) {
            if (constants.get(bit) != null) {
                known |= 1 << bit;
            }
        }
        return known;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return bits.skip(buffer, index, end);
    }

    @Override
    public Set<T> decode(Buffer buffer, int index) {
        return valueOf(bits.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, Set<T> value) {
        return bits.encode(buffer, index, numberOf(value));
    }

    @Override
    public NumberedCodec<Set<T>> numbered() {
        return this;
    }

    @Override
    public long number(Buffer buffer, int index) {
        return bits.decode(buffer, index);
    }

    @Override
    public int encodeNumber(Buffer buffer, int index, long number) {
        return checked.encode(buffer, index, number);
    }

    @Override
    public long numberOf(@Nullable Set<T> value) {
        if (value == null) {
            return NO_NUMBER;
        }
        long sent = 0;
        for (T constant : value) {
            int bit = constants.indexOf(constant);
            if (bit < 0) {
                throw new IllegalArgumentException("No bit for " + constant + " in this release");
            }
            sent |= 1L << bit;
        }
        return sent;
    }

    @Override
    public Set<T> valueOf(long number) {
        int known = (int) (number & knownBits);
        Set<T> set = setsByBits[known];
        if (set == null) {
            set = setOf(known);
            // a set never changes, so two threads that make the same one at once only make it twice
            setsByBits[known] = set;
        }
        return set;
    }

    private Set<T> setOf(int known) {
        List<T> set = new ArrayList<>();
        for (int bit = 0; bit < constants.size(); bit++) {
            T constant = constants.get(bit);
            if (constant != null && (known & (1 << bit)) != 0) {
                set.add(constant);
            }
        }
        return Set.copyOf(set);
    }
}
