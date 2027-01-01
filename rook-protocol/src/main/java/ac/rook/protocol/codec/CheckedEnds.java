/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec;

import org.jspecify.annotations.Nullable;

import java.util.Arrays;

// where a long part ends that a codec checked once, so a later walk over the same bytes jumps it and checks nothing
// twice
public final class CheckedEnds {
    // a shorter part is walked again sooner than it is found here
    private static final int SHORTEST = 256;
    private static final int MOST = 4096;
    private static final int FIRST_CAPACITY = 8;
    private static final int[] NOTHING = new int[0];
    private static final Object[] NOBODY = new Object[0];

    private int[] starts = NOTHING;
    private int[] ends = NOTHING;
    private @Nullable Object[] checkedBy = NOBODY;
    private int size;
    private boolean closed;

    // -1 unless this codec checked the part that starts here
    public int end(int start, Object codec) {
        int place = size == 0 ? -1 : Arrays.binarySearch(starts, 0, size, start);
        return place < 0 || checkedBy[place] != codec ? -1 : ends[place];
    }

    // the first walk meets the parts in the order they lie in
    public int open(int start) {
        if (closed || size == MOST || size > 0 && start <= starts[size - 1]) {
            return -1;
        }
        if (size == starts.length) {
            int capacity = Math.max(FIRST_CAPACITY, size * 2);
            starts = Arrays.copyOf(starts, capacity);
            ends = Arrays.copyOf(ends, capacity);
            checkedBy = Arrays.copyOf(checkedBy, capacity);
        }
        starts[size] = start;
        ends[size] = -1;
        checkedBy[size] = null;
        return size++;
    }

    public void close(int place, int end, Object codec) {
        if (place < 0) {
            return;
        }
        if (end - starts[place] >= SHORTEST) {
            ends[place] = end;
            checkedBy[place] = codec;
        } else if (place == size - 1) {
            size--;
        }
    }

    void clear() {
        size = 0;
    }

    // for a copy of the bytes from start to end, which other threads may read: it takes no new parts
    CheckedEnds copyOf(int start, int end) {
        CheckedEnds copy = new CheckedEnds();
        copy.closed = true;
        int found = Arrays.binarySearch(starts, 0, size, start);
        int from = found < 0 ? -found - 1 : found;
        int to = from;
        while (to < size && starts[to] < end) {
            to++;
        }
        if (to == from) {
            return copy;
        }
        copy.starts = new int[to - from];
        copy.ends = new int[to - from];
        copy.checkedBy = new Object[to - from];
        for (int place = from; place < to; place++) {
            boolean inside = checkedBy[place] != null && ends[place] <= end;
            copy.starts[place - from] = starts[place] - start;
            copy.ends[place - from] = inside ? ends[place] - start : -1;
            copy.checkedBy[place - from] = inside ? checkedBy[place] : null;
        }
        copy.size = to - from;
        return copy;
    }
}
