/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.click;

import ac.rook.core.player.client.tick.rate.TickRate;

final class ClickPool {

    private static final long CLICK = 1_000;

    private long used;

    boolean take(ButtonLimit limit) {
        if (limit.unlimited()) {
            return true;
        }
        if (used + CLICK > limit.maxBurst() * CLICK) {
            return false;
        }
        used += CLICK;
        return true;
    }

    void tickEnd(ButtonLimit limit, long tickNanos) {
        long free = limit.perSecond() * CLICK * tickNanos / TickRate.NANOS_PER_SECOND;
        used = limit.perSecond() == 0 ? 0 : Math.max(0, used - free);
    }
}
