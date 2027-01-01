/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.movement;

import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.latency.Latency;
import ac.rook.core.player.connection.transaction.PendingReads;
import ac.rook.core.simulation.setback.Setback;
import ac.rook.core.simulation.setback.SetbackPath;
import ac.rook.core.simulation.setback.knockback.PendingKnockbacks;

import java.util.concurrent.TimeUnit;

// how long a player may move on without a change the server sent: back once for each
public final class PendingChangeLimit {

    // a mobile connection can take this long to recover
    private static final long MOVEMENT_MARGIN = TimeUnit.MILLISECONDS.toNanos(500);
    private static final long READ_MARGIN = TimeUnit.MILLISECONDS.toNanos(1250); // a second, and what it delays

    private final RookPlayer player;
    private final Latency latency;
    private final PendingMovement movement;
    private long knockbackSetBack;
    private long changeSetBack;
    private long readSetBack;
    private long lateRead = PendingReads.NONE;

    public PendingChangeLimit(RookPlayer player) {
        this.player = player;
        this.latency = player.latency();
        this.movement = new PendingMovement(player);
    }

    public void tickEnd(long nanos) {
        if (!player.connectionLimits().enabled()) {
            return;
        }
        Setback setback = player.simulation().setback();
        long max = latency.baseline() + MOVEMENT_MARGIN;
        boolean anyLate = latency.pendingAge(nanos) > max;
        long knockback = anyLate ? movement.knockback() : PendingMovement.NONE;
        if (late(knockback, knockbackSetBack, max, nanos)
                && setBack(Limit.DELAYED_KNOCKBACK, knockback, max, setback.path(nanos), nanos)) {
            knockbackSetBack = knockback;
        }
        if (movement.appliesKnockback() && latency.measurable(nanos)) {
            setBackAlongBoth(setback, nanos);
        }
        long change = anyLate && movement.moved() ? movement.change() : PendingMovement.NONE;
        if (late(change, changeSetBack, max, nanos)
                && setBack(Limit.DELAYED_UPDATE, change, max, setback.path(nanos), nanos)) {
            changeSetBack = change;
        }
    }

    public void tickSimulated(long nanos) {
        if (lateRead <= player.transactions().lastTransactionReceived()) {
            player.simulation().setback().endPending();
            lateRead = PendingReads.NONE;
        }
        if (!player.connectionLimits().enabled()) {
            return;
        }
        long read = player.transactions().reads().oldest();
        if (latency.late(read, nanos)) {
            player.simulation().setback().startPending();
            lateRead = Math.min(lateRead, read);
        }
        if (movement.moved()) {
            setBackToStart(nanos);
        }
    }

    private void setBackToStart(long nanos) {
        long max = latency.baseline() + READ_MARGIN;
        if (late(lateRead, readSetBack, max, nanos)) {
            SetbackPath path = player.simulation().setback().pendingPath(nanos);
            if (setBack(Limit.DELAYED_UPDATE, lateRead, max, path, nanos)) {
                readSetBack = lateRead;
            }
        }
    }

    // two hits the client took at once, of which only the second moved it
    private void setBackAlongBoth(Setback setback, long nanos) {
        long between = setback.burstGap();
        if (between > 0) {
            String detail = TimeUnit.NANOSECONDS.toMillis(between) + " ms at once";
            ReachedLimit reached =
                    ReachedLimit.ofNanos(Limit.DELAYED_KNOCKBACK, between, PendingKnockbacks.BETWEEN_HITS, detail);
            player.limits().setBack(reached, setback.path(nanos), detail, nanos);
        }
    }

    // once for each, as the simulation holds the player to what it may have received. Where it checks nothing, again
    // after the client received the last setback
    private boolean late(long ping, long lastPing, long max, long nanos) {
        return (ping > lastPing || mayRepeat(nanos)) && latency.laterThan(max, ping, nanos);
    }

    private boolean mayRepeat(long nanos) {
        return !player.simulation().result().checked()
                && !player.mitigations().setbacks().running(nanos);
    }

    private boolean setBack(Limit limit, long ping, long max, SetbackPath path, long nanos) {
        long age = latency.pendingAge(ping, nanos);
        ReachedLimit reached = ReachedLimit.ofNanos(limit, age, max, "");
        return player.limits().setBack(reached, path, Latency.pendingDetail(age), nanos);
    }

    boolean moved() {
        return movement.moved();
    }
}
