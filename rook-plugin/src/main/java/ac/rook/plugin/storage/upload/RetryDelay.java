/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.upload;

import ac.rook.plugin.storage.failure.StorageFailure;

import java.time.Duration;
import java.util.function.DoubleSupplier;

// how long to wait after a failure. Random, or every server of a network returns at once
final class RetryDelay {

    static final Duration MIN = Duration.ofSeconds(5);
    static final Duration MAX = Duration.ofMinutes(5);
    private static final int MAX_DOUBLINGS = 6;

    private final DoubleSupplier random;
    private int failures;

    RetryDelay(DoubleSupplier random) {
        this.random = random;
    }

    Duration after(StorageFailure failure) {
        Duration longest = switch (failure) {
            case UNREACHABLE -> MIN.multipliedBy(1L << Math.min(failures, MAX_DOUBLINGS));
            case FULL, DENIED -> MAX;
            case NOT_ACCEPTED -> Duration.ZERO;
        };
        failures++;
        long millis = Math.min(longest.toMillis(), MAX.toMillis());
        return Duration.ofMillis((long) (millis * (0.5 + random.getAsDouble() / 2)));
    }

    void reset() {
        failures = 0;
    }
}
