/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction;

// the first client tick after each of the newest pongs. A frame handles its packets before it runs its ticks, so a pong
// that arrived after the client's tick n ended was handled before tick n + 1
public final class ReceivedTicks {

    public static final long NOT_RECEIVED = Long.MAX_VALUE;

    // about twelve seconds of two pings a server tick, a ring the newest pongs write over
    private static final int RECENT = 512;

    private final long[] ticks = new long[RECENT];
    private long newest;

    public void received(long ping, long ticksEnded) {
        for (long number = Math.max(newest + 1, ping - RECENT + 1); number <= ping; number++) {
            ticks[(int) (number % RECENT)] = ticksEnded + 1;
        }
        newest = Math.max(newest, ping);
    }

    // a ping older than the pongs it still holds was received at or before the oldest of them
    public long tick(long ping) {
        if (ping > newest) {
            return NOT_RECEIVED;
        }
        if (ping <= 0) {
            return 0;
        }
        return ticks[(int) (Math.max(ping, oldest()) % RECENT)];
    }

    private long oldest() {
        return Math.max(1, newest - RECENT + 1);
    }

    public boolean contains(long ping) {
        return ping <= 0 || ping >= oldest();
    }
}
