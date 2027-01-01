/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.clock.speed;

import ac.rook.core.player.client.tick.rate.TickRate;

import java.util.Locale;

final class ClockDetails {

    private static final double MILLISECOND = 1.0E6;
    private static final double SECOND = 1.0E9;

    private ClockDetails() {}

    static String of(long ticks, String fasterOrSlower, long span, long interval) {
        String details = String.format(
                Locale.ROOT,
                "%d %s %s than expected in %.1f seconds",
                ticks,
                ticks == 1 ? "tick" : "ticks",
                fasterOrSlower,
                span / SECOND);
        return interval == TickRate.DEFAULT_INTERVAL
                ? details
                : details + String.format(Locale.ROOT, " (%.0f ms per tick)", interval / MILLISECOND);
    }
}
