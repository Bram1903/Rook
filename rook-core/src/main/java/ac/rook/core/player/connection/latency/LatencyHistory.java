/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency;

import lombok.AccessLevel;
import lombok.Getter;

import java.util.Arrays;

final class LatencyHistory {

    private static final int SECONDS = 60;

    private final long[] values = new long[SECONDS];
    private final long[] sorted = new long[SECONDS];

    @Getter(AccessLevel.PACKAGE)
    private int count;

    private int next;

    void add(long value) {
        if (count == SECONDS) {
            int oldest = Arrays.binarySearch(sorted, 0, count, values[next]);
            count--;
            System.arraycopy(sorted, oldest + 1, sorted, oldest, count - oldest);
        }
        int found = Arrays.binarySearch(sorted, 0, count, value);
        int index = found < 0 ? -found - 1 : found;
        System.arraycopy(sorted, index, sorted, index + 1, count - index);
        sorted[index] = value;
        values[next] = value;
        next = (next + 1) % SECONDS;
        count++;
    }

    long minOfNewest(int seconds) {
        long min = Long.MAX_VALUE;
        for (int back = 1; back <= Math.min(seconds, count); back++) {
            min = Math.min(min, values[Math.floorMod(next - back, SECONDS)]);
        }
        return min;
    }

    long quantile(double share) {
        return sorted[(int) (share * (count - 1))];
    }
}
