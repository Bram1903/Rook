/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit;

import ac.rook.core.state.TriState;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

@Getter
public final class DigPick {

    private long tick = -1;
    private double range;

    @Setter(AccessLevel.PACKAGE)
    private boolean mayPassBorder;

    private @Nullable BlockHitReason unknown;

    @Getter(AccessLevel.NONE)
    private boolean couldPick;

    @Getter(AccessLevel.NONE)
    private boolean couldMiss;

    public TriState couldPick() {
        if (unknown != null) {
            return TriState.UNKNOWN;
        }
        return couldPick ? TriState.TRUE : TriState.FALSE;
    }

    public TriState couldPickIn(long tick) {
        return this.tick == tick ? couldPick() : TriState.UNKNOWN;
    }

    public boolean mayMissIn(long tick) {
        return this.tick != tick || unknown != null || couldMiss;
    }

    public void start(long tick, double range) {
        this.tick = tick;
        this.range = range;
        unknown = null;
        mayPassBorder = false;
        couldPick = false;
        couldMiss = false;
    }

    public void unknown(BlockHitReason reason) {
        if (unknown == null) {
            unknown = reason;
        }
    }

    public void picked() {
        couldPick = true;
    }

    public void missed() {
        couldMiss = true;
    }
}
