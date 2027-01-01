/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount.state.boost;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
public final class BoostStart {

    public static final long NOT_RECEIVED = Long.MAX_VALUE;

    static final BoostStart NONE = new BoostStart(0, Long.MIN_VALUE, Long.MIN_VALUE);

    private final int boostTimeTotal;

    @Setter(AccessLevel.PACKAGE)
    private long earliest;

    @Setter(AccessLevel.PACKAGE)
    private long latest;

    BoostStart(int boostTimeTotal) {
        this(boostTimeTotal, NOT_RECEIVED, NOT_RECEIVED);
    }

    private BoostStart(int boostTimeTotal, long earliest, long latest) {
        this.boostTimeTotal = boostTimeTotal;
        this.earliest = earliest;
        this.latest = latest;
    }

    // the boost may have gone on under another rider
    void paused(long since, long until) {
        if (this != NONE) {
            latest = latest >= until ? latest : Math.min(until, latest + until - since);
        }
    }
}
