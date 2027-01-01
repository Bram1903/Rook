/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.github;

import ac.rook.platform.http.RateLimit;

import java.net.http.HttpHeaders;
import java.time.Duration;
import java.time.Instant;

// https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api
final class GitHubRateLimit implements RateLimit {

    private static final int FORBIDDEN = 403;
    private static final int TOO_MANY_REQUESTS = 429;

    @Override
    public boolean exceeded(int status, HttpHeaders headers) {
        return status == TOO_MANY_REQUESTS || status == FORBIDDEN && isLimit(headers);
    }

    @Override
    public Duration untilReset(long epochSecond) {
        return Duration.ofSeconds(epochSecond - Instant.now().getEpochSecond());
    }

    private static boolean isLimit(HttpHeaders headers) {
        return headers.firstValue("Retry-After").isPresent()
                || headers.firstValue("X-RateLimit-Remaining")
                        .filter("0"::equals)
                        .isPresent();
    }
}
