/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.clock;

public final class FrameLoop {

    // Minecraft.runTick runs at most this many of the ticks a frame has due, and DeltaTracker leaves only the fraction
    public static final long MAX_TICKS_PER_UPDATE = 10;

    // Util.getMillis rounds the clock a frame reads down to a whole millisecond
    static final long CLOCK_RESOLUTION = 1_000_000L;

    // a thousandth of an interval, for the client's crystal against the server's and the kernel's slew of 500 parts per
    // million
    static final long DRIFT_PARTS = 1000;

    private FrameLoop() {}
}
