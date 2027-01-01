/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid.bubble;

import ac.rook.core.state.TriState;
import lombok.Getter;

// how many a player may be in that push up, as those above soul sand, and that pull down, as those above magma
@Getter
public final class BubbleColumns {

    private final BubbleCells up = new BubbleCells();
    private final BubbleCells down = new BubbleCells();

    public void clear() {
        up.clear();
        down.clear();
    }

    public void playerDead(TriState dead) {
        if (dead.isTrue()) {
            clear();
        } else if (!dead.isFalse()) {
            up.notCertain();
            down.notCertain();
        }
    }

    public void set(BubbleColumns columns) {
        up.set(columns.up);
        down.set(columns.down);
    }

    public void include(BubbleColumns columns) {
        up.include(columns.up);
        down.include(columns.down);
    }
}
