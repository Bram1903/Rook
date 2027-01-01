/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.clock;

// the intervals the client may have ticked at since the group before the newest. Minecraft.runTick reads its tick
// target before it handles its packets, so the frame that handled a change of the rate runs every tick it has due at
// the interval before it
final class RecentIntervals {

    private final long[] min = {Long.MAX_VALUE, Long.MAX_VALUE};
    private final long[] max = {0, 0};

    void add(long minInterval, long maxInterval) {
        min[0] = Math.min(min[0], minInterval);
        max[0] = Math.max(max[0], maxInterval);
    }

    void nextGroup(long minInterval, long maxInterval) {
        min[1] = min[0];
        max[1] = max[0];
        min[0] = minInterval;
        max[0] = maxInterval;
    }

    long min() {
        return Math.min(min[0], min[1]);
    }

    long max() {
        return Math.max(max[0], max[1]);
    }
}
