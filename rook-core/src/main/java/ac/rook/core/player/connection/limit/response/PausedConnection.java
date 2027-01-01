/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.response;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.latency.Latency;
import ac.rook.core.player.connection.limit.ConnectionConfig;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.event.packet.Hold;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.ListenContext;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.TimeUnit;

public final class PausedConnection {

    private static final long MAX_PAUSE = TimeUnit.SECONDS.toNanos(ConnectionConfig.DEFAULT.timeoutSeconds());

    // a delay gains the most in combat, and elsewhere a bad connection has as long to recover
    private static final long COMBAT_MARGIN = TimeUnit.MILLISECONDS.toNanos(250);
    private static final long DEFAULT_MARGIN = TimeUnit.MILLISECONDS.toNanos(750);

    private final RookPlayer player;
    private final Transactions transactions;
    private final ConfigHolder config;
    private final Latency latency;

    @Getter
    private volatile boolean paused;

    private long margin = DEFAULT_MARGIN;
    private long responsiveUntil = Long.MIN_VALUE; // at the earliest, if the client no longer responds
    private long lastPing;
    private boolean bundleOpen;
    private @Nullable Hold hold;

    public PausedConnection(RookPlayer player, ConfigHolder config) {
        this.player = player;
        this.transactions = player.transactions();
        this.config = config;
        this.latency = player.latency();
    }

    public void login() {
        bundleOpen = false;
    }

    public void bundleDelimiter(AfterContext context) {
        bundleOpen ^= !context.cancelled();
    }

    // PacketBundlePacker reads nothing of a bundle before its end, so none is held half
    public void toClient(ListenContext context) {
        if (paused) {
            tryResume(context.nanos());
            return;
        }
        if (context.nanos() < responsiveUntil) {
            return;
        }
        margin = player.combat().active(context.nanos()) ? COMBAT_MARGIN : DEFAULT_MARGIN;
        if (!unresponsive(context.nanos())) {
            responsiveUntil = responsiveUntil(context.nanos());
            return;
        }
        if (bundleOpen) {
            return;
        }
        paused = true;
        lastPing = transactions.lastTransactionSent();
        if (startsPause(context.nanos())) {
            hold = context.hold();
        }
    }

    private void tryResume(long nanos) {
        boolean receivedAll = transactions.lastTransactionReceived() >= lastPing;
        boolean ticks = latency.missingTicks(nanos) == 0;
        if (!(receivedAll && ticks) && unresponsive(nanos)) {
            return;
        }
        paused = false;
        player.limits().record(new ReachedLimit(Limit.PAUSED_CONNECTION, 0, 0, "ends"), nanos);
        if (hold != null) {
            transactions.released(lastPing, nanos);
            hold.release();
            hold = null;
            player.limits().resumed();
        }
    }

    public void quit() {
        if (hold != null) {
            player.limits().resumed();
        }
    }

    private boolean unresponsive(long nanos) {
        boolean late =
                isBetween(latency.pendingAge(nanos), maxPending()) || isBetween(latency.missingTicks(nanos), margin);
        return late && latency.measurable(nanos);
    }

    private long responsiveUntil(long nanos) {
        long pendingLeft = latency.baseline(MAX_PAUSE) - latency.pendingAge(nanos);
        long ticksLeft = -latency.missingTicks(nanos);
        return nanos + COMBAT_MARGIN + Math.min(pendingLeft, ticksLeft);
    }

    private static boolean isBetween(long age, long max) {
        return age > max && age < MAX_PAUSE;
    }

    private long maxPending() {
        return latency.baseline(MAX_PAUSE) + margin;
    }

    private boolean startsPause(long nanos) {
        long age = latency.silence(nanos);
        long max = age > latency.pendingAge(nanos) ? margin : maxPending();
        ReachedLimit reached = ReachedLimit.ofNanos(Limit.PAUSED_CONNECTION, age, max, "begins");
        if (!config.current().connection().pauseOutbound()
                || !player.recording().mitigates()) {
            player.limits().record(reached, nanos);
            return false;
        }
        String detail = latency.silenceDetail(nanos);
        return player.limits().apply(reached, LimitAction.PAUSE, detail, nanos);
    }

    public void responded(long nanos) {
        responsiveUntil = nanos;
        if (paused) {
            tryResume(nanos);
        }
    }
}
