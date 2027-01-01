/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import ac.rook.core.mitigation.limit.IntervalCounter;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitProcessor;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;

import java.util.concurrent.TimeUnit;

// the packet-limiter of Paper, which never sees a packet that is cancelled before it
final class CancelLimit {

    private static final int INTERVAL_SECONDS = 7;
    private static final int MAX = 500 * INTERVAL_SECONDS;

    private final RookPlayer player;
    private final IntervalCounter cancelled = new IntervalCounter(INTERVAL_SECONDS);
    private boolean disconnected;
    private long quietUntil = Long.MIN_VALUE; // a plugin cancelled it

    CancelLimit(RookPlayer player) {
        this.player = player;
    }

    void cancelled(long nanos) {
        int count = cancelled.add(nanos);
        if (disconnected
                || nanos < quietUntil
                || count <= MAX
                || player.limits().exempt(Limit.CANCELLED_PACKETS, nanos)) {
            return;
        }
        ReachedLimit reached = new ReachedLimit(Limit.CANCELLED_PACKETS, count, MAX);
        String detail = "more than " + MAX + " cancelled packets in " + INTERVAL_SECONDS + " seconds";
        disconnected = player.limits().disconnect(reached, LimitProcessor.TOO_MANY_PACKETS, detail, nanos);
        quietUntil = nanos + TimeUnit.SECONDS.toNanos(INTERVAL_SECONDS);
    }
}
