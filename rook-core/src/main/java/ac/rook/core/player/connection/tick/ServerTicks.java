/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.tick;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.rate.TickRate;
import lombok.Getter;

import java.util.concurrent.TimeUnit;

// the one way a server tick enters a player, live and in a replay alike, written into its recording before it is
// handled
public final class ServerTicks {

    private static final long STALL = 10 * TickRate.DEFAULT_INTERVAL;
    private static final long RECOVERY = 20 * TickRate.DEFAULT_INTERVAL;
    private static final long NETWORK_STALL = 2 * TickRate.DEFAULT_INTERVAL;

    private final RookPlayer player;

    @Getter
    private long started = Long.MIN_VALUE;

    // all the server sent before this has been seen
    @Getter
    private long seenUpTo = Long.MIN_VALUE;

    private long stalledUntil = Long.MIN_VALUE;
    private long networkStalledUntil = Long.MIN_VALUE;
    private long readNanos;

    public ServerTicks(RookPlayer player) {
        this.player = player;
    }

    public void serverTickStart(long nanos, long handledAt) {
        long previousReadNanos = readNanos;
        readNanos = player.user().readNanos();
        long late = handledAt - nanos - (readNanos - previousReadNanos);
        if (late > NETWORK_STALL && !networkStalled(handledAt + RECOVERY / 2)) {
            networkStall(new NetworkStall(TimeUnit.NANOSECONDS.toMillis(late)), handledAt);
        }
        serverTickStart(nanos);
    }

    private boolean late(long nanos) {
        return started != Long.MIN_VALUE && nanos - started > STALL;
    }

    public void serverTickStart(long nanos) {
        if (late(nanos)) {
            stalledUntil = nanos + RECOVERY;
        }
        started = nanos;
        seenUpTo = nanos;
        player.recording().serverTickStart(nanos);
        player.connectionLimits().responseTimeout().serverTickStart(nanos);
        player.connectionLimits().knownMovement().serverTickStart(nanos);
        player.transactions().serverTickStart(nanos);
        player.mitigations().serverTickStart(nanos);
        player.exemptions().serverTickStart(nanos);
        player.packetCancels().serverTickStart(nanos);
    }

    public void networkStall(NetworkStall stall, long nanos) {
        networkStalledUntil = nanos + RECOVERY;
        player.recording().event(NetworkStall.TYPE, stall, nanos);
    }

    public void serverTickEnd(long nanos) {
        seenUpTo = nanos;
        player.recording().serverTickEnd(nanos);
        player.transactions().serverTickEnd(nanos);
        player.trackers().world().serverTickEnd();
        player.trackers().inventory().serverTickEnd();
        player.deniedGlideLimit().serverTickEnd();
    }

    public boolean stalled(long nanos) {
        return late(nanos) || nanos < stalledUntil || networkStalled(nanos);
    }

    public boolean networkStalled(long nanos) {
        return nanos < networkStalledUntil;
    }
}
