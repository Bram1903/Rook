/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.id;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

// picked once a start, apart from those of other anticheats and those a plugin reserved
public final class PingIdPicker implements PingIdSource {

    // what it sends, where other anticheats send ids of a short, all above the highest start
    private static final IdRange INTAVE = new IdRange(0xF555_0000, 0xF555_FFFF);
    private static final int RANGE = 1 << 24;
    private static final int LOWEST_START = Integer.MIN_VALUE;
    private static final int HIGHEST_START = -65_536 - RANGE;
    private static final int TRIES = 1_000;

    private final RandomGenerator random;
    private final List<IdRange> reserved = new ArrayList<>();
    private volatile PingIds current;

    public PingIdPicker(RandomGenerator random) {
        this.random = random;
        this.current = pick(List.of());
    }

    @Override
    public PingIds current() {
        return current;
    }

    public synchronized void reserve(IdRange range) {
        List<IdRange> taken = new ArrayList<>(reserved);
        taken.add(range);
        if (current.range().overlaps(range)) {
            current = pick(taken);
        }
        reserved.add(range);
    }

    public synchronized void release(IdRange range) {
        reserved.remove(range);
    }

    private PingIds pick(List<IdRange> taken) {
        for (int attempt = 0; attempt < TRIES; attempt++) {
            int lowest = random.nextInt(LOWEST_START, HIGHEST_START);
            IdRange range = new IdRange(lowest, lowest + RANGE - 1);
            if (!range.overlaps(INTAVE) && taken.stream().noneMatch(range::overlaps)) {
                return PingIds.down(random.nextInt(lowest + 1, lowest + RANGE), range);
            }
        }
        throw new IllegalArgumentException("The reserved ids leave none for Rook");
    }
}
