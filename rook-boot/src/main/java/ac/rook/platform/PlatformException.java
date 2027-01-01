/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform;

import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;

public final class PlatformException extends IOException {

    private final transient @Nullable Duration retryDelay;

    private PlatformException(String message, @Nullable Duration retryDelay) {
        super(message);
        this.retryDelay = retryDelay;
    }

    public static PlatformException permanent(String message) {
        return new PlatformException(message, null);
    }

    public static PlatformException temporary(String message, Duration retryDelay) {
        return new PlatformException(message, retryDelay);
    }

    public Optional<Duration> retryDelay() {
        return Optional.ofNullable(retryDelay);
    }
}
