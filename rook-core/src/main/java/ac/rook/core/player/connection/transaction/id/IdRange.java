/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.id;

import java.util.random.RandomGenerator;

public record IdRange(int lowest, int highest) {

    // most anticheats send within these
    public static final IdRange SHORTS = new IdRange(Short.MIN_VALUE, Short.MAX_VALUE);

    public IdRange {
        if (lowest > highest) {
            throw new IllegalArgumentException("The lowest id " + lowest + " is above the highest " + highest);
        }
    }

    public long size() {
        return (long) highest - lowest + 1;
    }

    public boolean contains(int id) {
        return id >= lowest && id <= highest;
    }

    public boolean overlaps(IdRange other) {
        return lowest <= other.highest && other.lowest <= highest;
    }

    int any(RandomGenerator random) {
        return (int) random.nextLong(lowest, highest + 1L);
    }

    int wrap(long id) {
        return (int) (lowest + Math.floorMod(id - lowest, size()));
    }
}
