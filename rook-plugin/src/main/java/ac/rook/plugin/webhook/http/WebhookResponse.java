/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.http;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Function;

// delay is the time until the next post may be sent
public record WebhookResponse(int status, Duration delay) {

    public static final WebhookResponse NO_CONNECTION = new WebhookResponse(0, Duration.ZERO);

    private static final int TOO_LARGE = 413;
    private static final int LIMITED = 429;
    private static final Duration DEFAULT_WAIT = Duration.ofSeconds(5);
    private static final double MAX_WAIT_SECONDS = 3600;

    // https://docs.discord.com/developers/topics/rate-limits
    public static WebhookResponse of(int status, Function<String, Optional<String>> headers) {
        Optional<Duration> reset = headers.apply("X-RateLimit-Reset-After").flatMap(WebhookResponse::seconds);
        if (status == LIMITED) {
            Optional<Duration> retry = headers.apply("Retry-After").flatMap(WebhookResponse::seconds);
            return new WebhookResponse(status, retry.or(() -> reset).orElse(DEFAULT_WAIT));
        }
        boolean exhausted =
                headers.apply("X-RateLimit-Remaining").filter("0"::equals).isPresent();
        return new WebhookResponse(status, exhausted ? reset.orElse(Duration.ZERO) : Duration.ZERO);
    }

    public boolean sent() {
        return status >= 200 && status < 300;
    }

    public boolean limited() {
        return status == LIMITED;
    }

    public boolean gone() {
        return status == 401 || status == 403 || status == 404;
    }

    public boolean tooLarge() {
        return status == TOO_LARGE;
    }

    public boolean retryable() {
        return equals(NO_CONNECTION) || status >= 500;
    }

    public String cause() {
        return equals(NO_CONNECTION) ? "no connection" : "Discord responded with " + status;
    }

    private static Optional<Duration> seconds(String header) {
        try {
            double seconds = Math.clamp(Double.parseDouble(header), 0, MAX_WAIT_SECONDS);
            return Optional.of(Duration.ofMillis((long) Math.ceil(seconds * 1000)));
        } catch (IllegalArgumentException notANumber) {
            return Optional.empty();
        }
    }
}
