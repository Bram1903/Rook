/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.click;

import ac.rook.core.config.section.ConfigSection;
import ac.rook.core.player.client.tick.rate.TickRate;
import lombok.With;

// how fast one mouse button may click. 0 lifts either limit
@With
public record ButtonLimit(int perSecond, int perTick) {

    public static final ButtonLimit DEFAULT = new ButtonLimit(40, 6);

    private static final long MAX_HANG_NANOS = 2 * TickRate.NANOS_PER_SECOND;

    static ButtonLimit read(ConfigSection clicks, String button, ButtonLimit defaults) {
        return new ButtonLimit(
                Math.max(0, clicks.number(button + "-cps", defaults.perSecond())),
                Math.max(0, clicks.number(button + "-per-tick", defaults.perTick())));
    }

    boolean unlimited() {
        return perSecond == 0 && perTick == 0;
    }

    String describe() {
        if (perSecond == 0) {
            return "more than " + perTick + " per tick";
        }
        String rate = perSecond + " per second";
        return "more than " + (perTick == 0 ? rate : perTick + " per tick or " + rate);
    }

    // what a hand clicks meanwhile comes at once from a client that hung
    ButtonLimit after(long nanos) {
        long clicks = DEFAULT.perSecond * Math.min(nanos, MAX_HANG_NANOS) / TickRate.NANOS_PER_SECOND;
        return new ButtonLimit(perSecond, perTick + (int) clicks);
    }

    int maxBurst() {
        return perTick == 0 ? perSecond : perTick;
    }
}
