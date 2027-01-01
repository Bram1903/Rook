/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency.blink;

import ac.rook.core.player.client.tick.clock.FrameLoop;
import ac.rook.core.player.client.tick.rate.TickRate;
import lombok.Getter;

import java.util.concurrent.TimeUnit;

// the ticks a client kept back and sent at once. It ends 20 a second, so of more than that some waited
public final class Blink {

    private static final double DECAY = 2.0 / TickRate.DEFAULT_INTERVAL;
    private static final long MAX_WAITED = 2 * FrameLoop.MAX_TICKS_PER_UPDATE;
    static final int MIN_BURST = 3; // a slow frame brings two
    static final long MAX_BURST_GAP = TimeUnit.MILLISECONDS.toNanos(15);

    private int ticks;
    private double waited;

    @Getter
    private int burst;

    private long lastTickEnd;

    public void tickEnd(long nanos) {
        double left = waited(nanos);
        if (left == 0.0) {
            ticks = 1;
        } else if (left + 1.0 > waited) {
            ticks++;
        }
        burst = sinceTickEnd(nanos) < MAX_BURST_GAP ? burst + 1 : 1;
        waited = Math.min(left + 1.0, MAX_WAITED);
        lastTickEnd = nanos;
    }

    private double waited(long nanos) {
        return Math.max(0.0, waited - sinceTickEnd(nanos) * DECAY);
    }

    public long sinceTickEnd(long nanos) {
        return nanos - lastTickEnd;
    }

    public boolean inBurst(long nanos) {
        return burst >= MIN_BURST && sinceTickEnd(nanos) < MAX_BURST_GAP;
    }

    public boolean begins() {
        return ticks == 1;
    }

    public boolean longerThan(int max, long nanos) {
        return ticks > max && waited(nanos) > Math.min(max, FrameLoop.MAX_TICKS_PER_UPDATE);
    }

    // a teleport or a load is no movement of the player, so what comes after it counts from there
    public void restart() {
        ticks = 0;
        waited = 0.0;
        burst = 0;
    }
}
