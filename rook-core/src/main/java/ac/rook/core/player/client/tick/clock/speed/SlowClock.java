/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.clock.speed;

public record SlowClock(long ticks, long expected, long span, long interval) {

    public String details() {
        return ClockDetails.of(expected - ticks, "slower", span, interval);
    }
}
