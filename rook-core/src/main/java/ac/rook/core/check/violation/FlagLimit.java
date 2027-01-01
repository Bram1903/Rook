/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.mitigation.limit.IntervalCounter;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitProcessor;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.recording.Recording;

import java.util.concurrent.TimeUnit;

// a packet limiter of the server never counts what Rook cancels, so a flood of flagged packets is bounded here
final class FlagLimit {

    private static final int INTERVAL_SECONDS = 10;

    private final RookPlayer player;
    private final IntervalCounter counter = new IntervalCounter(INTERVAL_SECONDS);
    private boolean disconnected;
    private long quietUntil = Long.MIN_VALUE; // a plugin cancelled it

    FlagLimit(RookPlayer player) {
        this.player = player;
    }

    void flagged(CheckInfo check, int max, long nanos) {
        int flags = counter.add(nanos);
        if (disconnected || nanos < quietUntil || max <= 0 || flags <= max || !disconnects(check, nanos)) {
            return;
        }
        ReachedLimit reached = new ReachedLimit(Limit.FLAGS, flags, max);
        String detail = "more than " + max + " flags in " + INTERVAL_SECONDS + " seconds";
        disconnected = player.limits().disconnect(reached, LimitProcessor.TOO_MANY_PACKETS, detail, nanos);
        quietUntil = nanos + TimeUnit.SECONDS.toNanos(INTERVAL_SECONDS);
    }

    private boolean disconnects(CheckInfo check, long nanos) {
        Recording recording = player.recording();
        return recording.mitigates()
                && recording.punishes()
                && !player.exemptions().covers(check, Exempt.PUNISHMENT, nanos)
                && !player.limits().exempt(Limit.FLAGS, nanos);
    }
}
