/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.clock;

import ac.rook.core.player.client.tick.clock.speed.FastClock;
import org.jspecify.annotations.Nullable;

// the most ticks the client can have run since the pings it received. Its latest tick can have ended no earlier than
// the tick before it plus an interval, nor than each group's bound, and what runs past real time is time ahead
final class MaxTicks {

    private boolean running;
    private long earliest;
    private long since;
    private long lastInterval;
    private @Nullable FastClock fastClock;

    void tickEnd(long now, PongGroups groups, long minInterval, long maxInterval) {
        fastClock = null;
        // DeltaTracker carries its fraction across a change of the target and divides it by the new one
        long advance = minInterval == lastInterval ? minInterval - minInterval / FrameLoop.DRIFT_PARTS : 0;
        lastInterval = minInterval;
        if (running) {
            earliest += advance;
        }
        // the frame that received the newest may have read its clock before it was sent, and have ten ticks due as the
        // next frame does
        bound(groups.sent(0), 2 * FrameLoop.MAX_TICKS_PER_UPDATE * maxInterval);
        // the frame after the one that received it read its clock after it was sent, and may have ten due
        bound(groups.sent(1), FrameLoop.MAX_TICKS_PER_UPDATE * maxInterval);
        // the frame before the newest group's read its clock after it was sent, and left less than one tick due
        bound(groups.sent(2), 0);
        if (!running) {
            return;
        }
        long time = earliest - now;
        if (time <= 0) {
            return;
        }
        long ticks = (time + minInterval - 1) / minInterval;
        fastClock = new FastClock(ticks, time, now - since, minInterval);
        // a tick that flagged is not counted again, so a client that stops running fast stops flagging
        earliest -= ticks * minInterval;
    }

    @Nullable
    FastClock fastClock() {
        return fastClock;
    }

    private void bound(long sentAt, long limit) {
        if (sentAt == PongGroups.NONE) {
            return;
        }
        long bound = sentAt - limit - FrameLoop.CLOCK_RESOLUTION;
        if (!running || bound > earliest) {
            earliest = bound;
            since = sentAt;
            running = true;
        }
    }
}
