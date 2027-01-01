/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.http;

import java.net.http.HttpHeaders;
import java.time.Duration;
import java.util.Optional;

final class RetryDelay {

    private static final Duration DEFAULT = Duration.ofMinutes(1);
    private static final Duration MIN = Duration.ofSeconds(1);
    private static final Duration MAX = Duration.ofDays(1);

    private RetryDelay() {}

    static Duration rateLimited(RateLimit limit, HttpHeaders headers) {
        return retryAfter(headers)
                .or(() -> number(headers, "X-RateLimit-Reset").map(limit::untilReset))
                .map(RetryDelay::clamped)
                .orElse(DEFAULT);
    }

    static Duration serverError(HttpHeaders headers) {
        return retryAfter(headers).map(RetryDelay::clamped).orElse(Duration.ZERO);
    }

    private static Optional<Duration> retryAfter(HttpHeaders headers) {
        return number(headers, "Retry-After").map(Duration::ofSeconds);
    }

    private static Optional<Long> number(HttpHeaders headers, String name) {
        try {
            return headers.firstValue(name).map(value -> Long.parseLong(value.trim()));
        } catch (NumberFormatException noNumber) {
            return Optional.empty();
        }
    }

    private static Duration clamped(Duration delay) {
        if (delay.compareTo(MIN) < 0) {
            return MIN;
        }
        return delay.compareTo(MAX) > 0 ? MAX : delay;
    }
}
