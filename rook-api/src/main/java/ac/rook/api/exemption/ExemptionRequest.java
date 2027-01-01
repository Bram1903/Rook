/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.exemption;

import java.time.Duration;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

record ExemptionRequest(
        RookExemptionScope scope, Set<RookExemptionType> types, Optional<Duration> duration, String reason)
        implements RookExemptionRequest {

    @Override
    public RookExemptionRequest types(RookExemptionType first, RookExemptionType... others) {
        Set<RookExemptionType> types = EnumSet.of(first, others);
        if (scope.ofLimits() && !types.contains(RookExemptionType.ALL)) {
            throw new IllegalArgumentException("A limit can only be exempted with ALL, not " + types);
        }
        return new ExemptionRequest(scope, Collections.unmodifiableSet(types), duration, reason);
    }

    @Override
    public RookExemptionRequest lasting(Duration duration) {
        if (!duration.isPositive()) {
            throw new IllegalArgumentException("The duration of an exemption must be positive: " + duration);
        }
        return new ExemptionRequest(scope, types, Optional.of(duration), reason);
    }

    @Override
    public RookExemptionRequest reason(String reason) {
        return new ExemptionRequest(scope, types, duration, Objects.requireNonNull(reason, "reason"));
    }
}
