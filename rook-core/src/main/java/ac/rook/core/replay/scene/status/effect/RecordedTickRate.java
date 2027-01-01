/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.status.effect;

import ac.rook.core.player.client.tick.rate.TickRate;

import java.time.Duration;

// ticks a second, and since when. Without one sent it is the rate every server starts with
public record RecordedTickRate(float ticksPerSecond, long sinceNanos, boolean sent) {

    public Duration of(int ticks) {
        return Duration.ofNanos((long) (ticks / (double) ticksPerSecond * TickRate.NANOS_PER_SECOND));
    }
}
