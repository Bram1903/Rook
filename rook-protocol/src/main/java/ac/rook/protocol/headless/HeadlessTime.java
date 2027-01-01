/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.headless;

import ac.rook.protocol.time.TimeSource;

import java.util.concurrent.atomic.AtomicLong;

public final class HeadlessTime implements TimeSource {
    private final AtomicLong now = new AtomicLong();

    @Override
    public long nanos() {
        return now.get();
    }

    public void observe(long nanos) {
        now.accumulateAndGet(nanos, Math::max);
    }

    void advanceTo(long nanos) {
        long current = now.get();
        while (nanos >= current) {
            if (now.compareAndSet(current, nanos)) {
                return;
            }
            current = now.get();
        }
        throw new IllegalArgumentException(
                "Cannot move the time back from " + current + " to " + nanos + " nanoseconds");
    }
}
