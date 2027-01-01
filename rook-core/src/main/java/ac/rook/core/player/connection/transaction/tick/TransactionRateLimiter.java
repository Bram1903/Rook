/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.tick;

import java.util.concurrent.TimeUnit;

final class TransactionRateLimiter {

    static final int MAX_TICKS_PER_SECOND = 30;

    private final long[] acquired = new long[MAX_TICKS_PER_SECOND];
    private int count;
    private int oldest;

    boolean overLimit(long nanos) {
        return count == acquired.length && nanos - acquired[oldest] < TimeUnit.SECONDS.toNanos(1);
    }

    void acquire(long nanos) {
        if (count < acquired.length) {
            acquired[count++] = nanos;
            return;
        }
        acquired[oldest] = nanos;
        oldest = (oldest + 1) % acquired.length;
    }
}
