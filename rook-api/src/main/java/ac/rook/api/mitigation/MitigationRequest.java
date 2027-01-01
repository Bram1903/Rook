/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.mitigation;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

record MitigationRequest(RookMitigationType type, double factor, Optional<Duration> duration, String reason)
        implements RookMitigationRequest {

    @Override
    public RookMitigationRequest lasting(Duration duration) {
        if (!duration.isPositive()) {
            throw new IllegalArgumentException("The duration of a mitigation must be positive: " + duration);
        }
        if (type == RookMitigationType.SETBACK) {
            throw new IllegalArgumentException("A setback has no duration");
        }
        return new MitigationRequest(type, factor, Optional.of(duration), reason);
    }

    @Override
    public RookMitigationRequest reason(String reason) {
        return new MitigationRequest(type, factor, duration, Objects.requireNonNull(reason, "reason"));
    }
}
