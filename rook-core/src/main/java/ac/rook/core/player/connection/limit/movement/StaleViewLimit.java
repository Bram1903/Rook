/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.movement;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.latency.Latency;
import ac.rook.core.simulation.setback.SetbackPath;

import java.util.concurrent.TimeUnit;

public final class StaleViewLimit {

    private static final long MAX_SILENCE = TimeUnit.SECONDS.toNanos(3);

    private final RookPlayer player;
    private final Latency latency;
    private final PendingChangeLimit pending;
    private boolean setBack;

    public StaleViewLimit(RookPlayer player, PendingChangeLimit pending) {
        this.player = player;
        this.latency = player.latency();
        this.pending = pending;
    }

    // once until the client responds again
    public void setBack(long nanos) {
        if (!stale(nanos)) {
            setBack = false;
            return;
        }
        if (!setBack && pending.moved()) {
            SetbackPath path = player.simulation().setback().pendingPath(nanos);
            setBack = player.limits().setBack(reached(nanos), path, latency.silenceDetail(nanos), nanos);
        }
    }

    public boolean cancels(MitigationType type, long nanos) {
        return stale(nanos)
                && player.limits()
                        .applyUnrecorded(reached(nanos), LimitAction.of(type), latency.silenceDetail(nanos), nanos);
    }

    private boolean stale(long nanos) {
        return latency.silence(nanos) >= MAX_SILENCE
                && !player.serverTicks().stalled(nanos)
                && player.connectionLimits().enabled();
    }

    private ReachedLimit reached(long nanos) {
        return ReachedLimit.ofNanos(Limit.LAG_SPIKE, latency.silence(nanos), MAX_SILENCE, "");
    }
}
