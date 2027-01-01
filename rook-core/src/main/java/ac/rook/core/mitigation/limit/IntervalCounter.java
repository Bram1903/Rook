/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit;

import java.util.concurrent.TimeUnit;

public final class IntervalCounter {

    private final long interval;
    private int count;
    private long firstNanos;

    public IntervalCounter(int seconds) {
        this.interval = TimeUnit.SECONDS.toNanos(seconds);
    }

    public int add(long nanos) {
        if (count == 0 || nanos - firstNanos > interval) {
            count = 0;
            firstNanos = nanos;
        }
        return ++count;
    }
}
