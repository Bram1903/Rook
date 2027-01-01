/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation.level;

import java.util.Arrays;

final class Levels {

    private final int[] levels;
    private final long[] fallingSince;

    Levels(int count) {
        this.levels = new int[count];
        this.fallingSince = new long[count];
    }

    int raise(int index, long decayNanos, long nanos) {
        int level = at(index, decayNanos, nanos);
        long since = level == 0 ? nanos : fallingSince[index] + (levels[index] - level) * decayNanos;
        set(index, level + 1, since);
        return level + 1;
    }

    int at(int index, long decayNanos, long nanos) {
        int level = levels[index];
        if (level == 0 || decayNanos <= 0) {
            return level;
        }
        long decayed = Math.max(0, nanos - fallingSince[index]) / decayNanos;
        return (int) Math.max(0, level - decayed);
    }

    int rawLevel(int index) {
        return levels[index];
    }

    long fallingSince(int index) {
        return fallingSince[index];
    }

    void set(int index, int level, long fallingSince) {
        levels[index] = level;
        this.fallingSince[index] = fallingSince;
    }

    void clear() {
        Arrays.fill(levels, 0);
    }
}
