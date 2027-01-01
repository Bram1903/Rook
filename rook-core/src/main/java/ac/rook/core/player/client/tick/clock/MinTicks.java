/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.clock;

import ac.rook.core.player.client.tick.clock.speed.SlowClock;
import org.jspecify.annotations.Nullable;

// the fewest ticks the client can have ended over a span of groups. The frame that sent the span's first pong read its
// clock before that pong arrived, and the frame after the one that sent the group two before the newest read its clock
// after that ping was sent, so the ticks between them number more than the time between, less one
final class MinTicks {

    private static final int GROUPS_PER_BOUND = 2;

    private boolean open;
    private long start;
    private long ticks;
    private int groupsInSpan;
    private long ticksInGroup;
    private long minInterval;
    private long maxInterval;
    private @Nullable SlowClock slowClock;

    void tickEnd() {
        ticks++;
        ticksInGroup++;
    }

    // the configuration before a login runs frames that tick nothing
    void login() {
        open = false;
    }

    void pong() {
        slowClock = null;
    }

    void nextGroup(PongGroups groups, long min, long max) {
        long opened = groups.opened();
        long sent = groups.sent(GROUPS_PER_BOUND);
        boolean dropped = ticksInGroup >= FrameLoop.MAX_TICKS_PER_UPDATE && mayHaveDropped(groups, min);
        ticksInGroup = 0;
        if (!open || sent == PongGroups.NONE || dropped || min != minInterval || max != maxInterval) {
            start(opened, min, max);
            return;
        }
        if (++groupsInSpan < GROUPS_PER_BOUND) {
            return;
        }
        long span = sent - start - FrameLoop.CLOCK_RESOLUTION;
        long interval = maxInterval + maxInterval / FrameLoop.DRIFT_PARTS;
        if ((ticks + 1) * interval < span) {
            slowClock = new SlowClock(ticks, span / interval, span, maxInterval);
            start(opened, min, max);
        }
    }

    // Minecraft.runTick reads its clock ahead of the packets it handles, and those can take seconds
    private static boolean mayHaveDropped(PongGroups groups, long minInterval) {
        long sent = groups.sent(GROUPS_PER_BOUND + 1);
        return sent == PongGroups.NONE
                || groups.opened() - sent + FrameLoop.CLOCK_RESOLUTION >= FrameLoop.MAX_TICKS_PER_UPDATE * minInterval;
    }

    @Nullable
    SlowClock slowClock() {
        return slowClock;
    }

    private void start(long opened, long min, long max) {
        open = true;
        start = opened;
        ticks = 0;
        groupsInSpan = 0;
        minInterval = min;
        maxInterval = max;
    }
}
