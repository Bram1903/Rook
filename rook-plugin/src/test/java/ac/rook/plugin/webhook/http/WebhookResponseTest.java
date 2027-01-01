/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.http;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class WebhookResponseTest {

    @Test
    void waitsAsLongAsDiscordRequests() {
        assertThat(delay(429, Map.of("Retry-After", "1.5"))).isEqualTo(Duration.ofMillis(1500));
        assertThat(delay(429, Map.of("Retry-After", "soon", "X-RateLimit-Reset-After", "2")))
                .isEqualTo(Duration.ofSeconds(2));
        assertThat(delay(429, Map.of())).isPositive();
        assertThat(delay(429, Map.of("Retry-After", "1e300"))).isLessThanOrEqualTo(Duration.ofHours(1));
        assertThat(delay(200, Map.of("X-RateLimit-Remaining", "0", "X-RateLimit-Reset-After", "0.25")))
                .isEqualTo(Duration.ofMillis(250));
        assertThat(delay(200, Map.of("X-RateLimit-Remaining", "3", "X-RateLimit-Reset-After", "0.25")))
                .isZero();
    }

    private static Duration delay(int status, Map<String, String> headers) {
        return WebhookResponse.of(status, name -> Optional.ofNullable(headers.get(name)))
                .delay();
    }
}
