/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.marlow.crystal;

import lombok.AccessLevel;
import lombok.Getter;

final class HiddenCrystal {

    private static final int HIDDEN_TICKS = 30; // KeptCrystals.HIDDEN_TICKS of Marlow's Crystal Optimizer

    private final int entityId;
    private final long tick;
    private final int sequence;

    @Getter(AccessLevel.PACKAGE)
    private boolean certain;

    HiddenCrystal(int entityId, long tick, int sequence, boolean certain) {
        this.entityId = entityId;
        this.tick = tick;
        this.sequence = sequence;
        this.certain = certain;
    }

    boolean hides(int entityId, long tick) {
        return this.entityId == entityId && !endedBy(tick);
    }

    boolean endedBy(long tick) {
        return tick - this.tick >= HIDDEN_TICKS;
    }

    boolean shownBy(int acknowledged) {
        return sequence < acknowledged;
    }

    void mayBeShown() {
        certain = false;
    }
}
