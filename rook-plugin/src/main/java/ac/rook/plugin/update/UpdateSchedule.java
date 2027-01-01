/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.update;

import java.time.Duration;
import java.util.random.RandomGenerator;

// when the next check is. Random, since the servers of a host start together
final class UpdateSchedule {

    private static final Duration MAX_FIRST_DELAY = Duration.ofMinutes(1);
    private static final Duration INTERVAL = Duration.ofHours(12);
    private static final Duration MAX_JITTER = Duration.ofHours(1);
    private static final Duration FIRST_RETRY_DELAY = Duration.ofHours(1);

    private final RandomGenerator random;
    private Duration retryDelay = FIRST_RETRY_DELAY;

    UpdateSchedule(RandomGenerator random) {
        this.random = random;
    }

    Duration firstDelay() {
        return randomUpTo(MAX_FIRST_DELAY);
    }

    Duration delayAfterSuccess() {
        retryDelay = FIRST_RETRY_DELAY;
        return INTERVAL.plus(randomUpTo(MAX_JITTER));
    }

    // never sooner than the delay the platform gave
    Duration delayAfterFailure(Duration minDelay) {
        Duration next = retryDelay.compareTo(minDelay) > 0 ? retryDelay : minDelay;
        Duration doubled = retryDelay.multipliedBy(2);
        retryDelay = doubled.compareTo(INTERVAL) < 0 ? doubled : INTERVAL;
        return next;
    }

    private Duration randomUpTo(Duration max) {
        return Duration.ofMillis(random.nextLong(max.toMillis()));
    }
}
