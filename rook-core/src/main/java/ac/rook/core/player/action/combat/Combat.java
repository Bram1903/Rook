/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.combat;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.concurrent.TimeUnit;

public final class Combat {

    public static final int NO_TARGET = -1;

    private static final long DURATION = TimeUnit.SECONDS.toNanos(1);
    private static final long PAUSE = TimeUnit.SECONDS.toNanos(3); // between two hits of one combat
    public static final long NEVER = Long.MIN_VALUE;

    private long lastHit = NEVER;

    @Getter
    @Setter(AccessLevel.PACKAGE)
    private long lastAttack = NEVER;

    @Getter
    @Setter(AccessLevel.PACKAGE)
    private int target = NO_TARGET;

    public boolean active(long nanos) {
        return hitWithin(DURATION, nanos);
    }

    public boolean ongoing(long nanos) {
        return hitWithin(PAUSE, nanos);
    }

    private boolean hitWithin(long duration, long nanos) {
        return lastHit != NEVER && nanos - lastHit < duration;
    }

    void hit(long nanos) {
        lastHit = nanos;
    }

    void end() {
        lastHit = NEVER;
        target = NO_TARGET;
    }
}
