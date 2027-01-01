/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.modrinth;

import ac.rook.platform.http.RateLimit;

import java.net.http.HttpHeaders;
import java.time.Duration;

// https://docs.modrinth.com/api/#ratelimits
final class ModrinthRateLimit implements RateLimit {

    private static final int TOO_MANY_REQUESTS = 429;

    @Override
    public boolean exceeded(int status, HttpHeaders headers) {
        return status == TOO_MANY_REQUESTS;
    }

    @Override
    public Duration untilReset(long seconds) {
        return Duration.ofSeconds(seconds);
    }
}
