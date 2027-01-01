/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel.server;

import lombok.AccessLevel;
import lombok.Getter;

import java.util.Arrays;

final class TickSerials {

    static final long OPEN = Long.MAX_VALUE;

    private long[] serials = new long[8];
    private long[] ends = new long[8];

    @Getter(AccessLevel.PACKAGE)
    private int size;

    void add(long serial) {
        if (size == serials.length) {
            serials = Arrays.copyOf(serials, size * 2);
            ends = Arrays.copyOf(ends, size * 2);
        }
        serials[size] = serial;
        ends[size] = OPEN;
        size++;
    }

    void end(long end) {
        for (int index = size - 1; index >= 0 && ends[index] == OPEN; index--) {
            ends[index] = end;
        }
    }

    long serial(int index) {
        return serials[index];
    }

    long end(int index) {
        return ends[index];
    }

    int indexOf(long serial) {
        for (int index = 0; index < size; index++) {
            if (serials[index] == serial) {
                return index;
            }
        }
        return -1;
    }

    void remove(int index) {
        System.arraycopy(serials, index + 1, serials, index, size - index - 1);
        System.arraycopy(ends, index + 1, ends, index, size - index - 1);
        size--;
    }

    void clear() {
        size = 0;
    }
}
