/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.click;

import ac.rook.core.player.client.tick.rate.TickRate;

final class ClickRate {

    private final int[] clicks = new int[TickRate.TICKS_PER_SECOND];
    private int tick;
    private int sum;

    void add(int count) {
        clicks[tick] += count;
        sum += count;
    }

    void tickEnd() {
        tick = (tick + 1) % clicks.length;
        sum -= clicks[tick];
        clicks[tick] = 0;
    }

    int perSecond() {
        return sum;
    }
}
