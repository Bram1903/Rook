/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.dimensions;

import lombok.Getter;

public final class PoseChange {

    private long end = Long.MIN_VALUE;

    @Getter
    private int changes;

    private int riddenTicks;

    public void changed() {
        changes++;
        end = Long.MAX_VALUE;
    }

    public void endsAt(long tick, int change) {
        if (change == changes) {
            end = tick;
        }
    }

    public void animatesUntil(long tick) {
        end = Math.max(end, tick);
    }

    // AbstractHorse.tick of 1.21.5, where standCounter runs only while the player rides
    public void animatesWhileRidden(int ticks) {
        riddenTicks = ticks;
    }

    public void ridden(long tick, int animationTicks) {
        if (riddenTicks > 0 && --riddenTicks == 0) {
            animatesUntil(tick + animationTicks);
        }
    }

    public boolean open() {
        return end == Long.MAX_VALUE;
    }

    public boolean mayAnimate(long tick) {
        return riddenTicks > 0 || tick <= end;
    }
}
