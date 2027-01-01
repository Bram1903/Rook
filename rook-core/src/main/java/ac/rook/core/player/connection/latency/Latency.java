/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency;

import ac.rook.core.alert.PlayerStats;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.latency.blink.Blink;
import ac.rook.core.player.connection.transaction.PendingReads;
import ac.rook.core.player.connection.transaction.Transactions;
import lombok.Getter;

import java.util.concurrent.TimeUnit;

// how far the player's view is behind the server, how long the client is silent and what is usual for it. It only
// measures: what follows is up to ConnectionLimits and the checks
public final class Latency {

    private static final long TICKING = TimeUnit.SECONDS.toNanos(1);
    private static final long LATE_MARGIN = TimeUnit.MILLISECONDS.toNanos(250);
    private static final long JUST_JOINED = TimeUnit.SECONDS.toNanos(3);

    private final RookPlayer player;
    private final Transactions transactions;
    private final SteadyLatency steady = new SteadyLatency();

    @Getter
    private final Blink blink = new Blink();

    private long ticksSince;

    public Latency(RookPlayer player) {
        this.player = player;
        this.transactions = player.transactions();
    }

    public void tickEnd(long nanos) {
        if (blink.sinceTickEnd(nanos) >= TICKING) {
            ticksSince = nanos;
        }
        blink.tickEnd(nanos);
        if (!player.clientLoad().loading() && transactions.receivedAny()) {
            steady.sample(viewAge(nanos), nanos);
        }
    }

    // a client that loads and a server that stood still make every latency look long
    public boolean measurable(long nanos) {
        return !player.clientLoad().loading() && !player.serverTicks().stalled(nanos);
    }

    // how long ago the server sent the newest that the client certainly has
    public long viewAge(long nanos) {
        return nanos - transactions.viewSentAt();
    }

    public long pendingAge(long nanos) {
        return transactions.oldestPendingAge(nanos);
    }

    public long pendingAge(long ping, long nanos) {
        return nanos - transactions.sentNanos(ping);
    }

    // how long the client has responded to pings and ended no tick. It plays on nothing it receives then either
    public long missingTicks(long nanos) {
        return player.ticks().clock().missingAge(nanos);
    }

    public long silence(long nanos) {
        return Math.max(pendingAge(nanos), missingTicks(nanos));
    }

    public String silenceDetail(long nanos) {
        long missing = missingTicks(nanos);
        return missing > pendingAge(nanos)
                ? "sent no ticks for " + TimeUnit.NANOSECONDS.toMillis(missing) + " ms"
                : pendingDetail(pendingAge(nanos));
    }

    public static String pendingDetail(long age) {
        return "no response for " + TimeUnit.NANOSECONDS.toMillis(age) + " ms";
    }

    // a client that ticks all that time has the pings. Back from an outage, its ticks arrive ahead of its pongs
    public boolean ticksFor(long duration, long nanos) {
        return blink.sinceTickEnd(nanos) < TICKING && nanos - ticksSince >= duration && measurable(nanos);
    }

    public boolean late(long ping, long nanos) {
        return laterThan(baseline() + LATE_MARGIN, ping, nanos);
    }

    public boolean laterThan(long max, long ping, long nanos) {
        return ping != PendingReads.NONE
                && pendingAge(nanos) > max
                && pendingAge(ping, nanos) > max
                && measurable(nanos);
    }

    public long baseline() {
        return baseline(JUST_JOINED);
    }

    public long baseline(long untilMeasured) {
        return steady.baseline(untilMeasured);
    }

    public long maxBaseline() {
        return steady.maxPending(JUST_JOINED);
    }

    public long compensation(long max) {
        return steady.compensation(max);
    }

    // safe on any thread
    public int ping() {
        return steady.measured() ? (int) TimeUnit.NANOSECONDS.toMillis(steady.nanos()) : PlayerStats.UNMEASURED;
    }
}
