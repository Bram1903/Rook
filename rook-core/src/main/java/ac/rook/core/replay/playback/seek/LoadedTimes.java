/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback.seek;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public final class LoadedTimes {

    private static final int MAX_TIMES = 1 << 16;

    private final NavigableMap<Long, Long> lastByFirst = new TreeMap<>();

    LoadedTimes() {}

    public boolean isEmpty() {
        return lastByFirst.isEmpty();
    }

    public long first() {
        return lastByFirst.firstKey();
    }

    public long last() {
        return lastByFirst.lastEntry().getValue();
    }

    public long after(long nanos) {
        if (contains(nanos)) {
            return nanos;
        }
        Long next = lastByFirst.higherKey(nanos);
        return next != null ? next : last();
    }

    public long before(long nanos) {
        Map.Entry<Long, Long> before = lastByFirst.floorEntry(nanos);
        return before != null ? Math.min(nanos, before.getValue()) : first();
    }

    // past that many, the last one goes on to the end of the new one
    void add(long firstNanos, long lastNanos) {
        if (lastNanos >= firstNanos) {
            lastByFirst.put(lastByFirst.size() < MAX_TIMES ? firstNanos : lastByFirst.lastKey(), lastNanos);
        }
    }

    private boolean contains(long nanos) {
        Map.Entry<Long, Long> before = lastByFirst.floorEntry(nanos);
        return before != null && nanos <= before.getValue();
    }
}
