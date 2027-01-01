/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec;

import java.util.Arrays;

// where each stack nested in a copied one ends, so its bytes are walked once and not again for every level around it
// a copied stack is read by the thread of its connection and by any thread it was handed to
public final class NestedStackEnds {
    private static final int FIRST_CAPACITY = 8;
    private static final int[] NOTHING = new int[0];

    private int[] starts = NOTHING;
    private int[] ends = NOTHING;
    private int size;

    public synchronized int end(int start) {
        int place = Arrays.binarySearch(starts, 0, size, start);
        return place < 0 ? -1 : ends[place];
    }

    // the first walk meets the stacks in the order they lie in
    public synchronized int open(int start) {
        if (size > 0 && start <= starts[size - 1]) {
            return -1;
        }
        if (size == starts.length) {
            int capacity = Math.max(FIRST_CAPACITY, size * 2);
            starts = Arrays.copyOf(starts, capacity);
            ends = Arrays.copyOf(ends, capacity);
        }
        starts[size] = start;
        ends[size] = -1;
        return size++;
    }

    public synchronized void close(int place, int end) {
        if (place >= 0) {
            ends[place] = end;
        }
    }
}
