/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.border;

import ac.rook.core.player.client.tick.rate.TickRate;

// WorldBorder.MovingBorderExtent, which the client moves by its clock or by its ticks
final class BorderSize {

    // Minecraft.runTick, the ticks that one frame runs at most
    private static final long MAX_BURST = 10 * TickRate.DEFAULT_INTERVAL;

    private final double from;
    private final double to;
    private final long duration;
    private final long sentAt;
    private long minElapsed = -MAX_BURST;
    private long maxElapsed = MAX_BURST;

    BorderSize(double size) {
        this(size, size, 0L, 0L);
    }

    BorderSize(double from, double to, long duration, long sentAt) {
        this.from = from;
        this.to = to;
        this.duration = duration;
        this.sentAt = sentAt;
    }

    boolean moves() {
        return from != to;
    }

    void tickEnd(long nanos, long certainlyElapsed) {
        minElapsed += certainlyElapsed;
        maxElapsed = Math.max(maxElapsed + TickRate.DEFAULT_INTERVAL, nanos - sentAt + MAX_BURST);
    }

    double min() {
        return Math.min(after(minElapsed), after(maxElapsed));
    }

    double max() {
        return Math.max(after(minElapsed), after(maxElapsed));
    }

    private double after(long elapsed) {
        long moved = Math.max(elapsed, 0L);
        return moved >= duration ? to : from + (to - from) * moved / duration;
    }
}
