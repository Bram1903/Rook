/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid.bubble;

import ac.rook.core.state.TriState;
import lombok.Getter;

// the blocks of a bubble column a player may be in, of which those with nothing above them push harder
@Getter
public final class BubbleCells {

    private int inside;
    private int above;
    private int certainlyInside;
    private int certainlyAbove;

    public boolean isEmpty() {
        return inside == 0 && above == 0;
    }

    // where there are too many blocks to look at
    public void uncertain(int cells) {
        inside = cells;
        above = cells;
    }

    void clear() {
        inside = 0;
        above = 0;
        certainlyInside = 0;
        certainlyAbove = 0;
    }

    void set(BubbleCells cells) {
        inside = cells.inside;
        above = cells.above;
        certainlyInside = cells.certainlyInside;
        certainlyAbove = cells.certainlyAbove;
    }

    void notCertain() {
        certainlyInside = 0;
        certainlyAbove = 0;
    }

    void include(BubbleCells cells) {
        inside = Math.max(inside, cells.inside);
        above = Math.max(above, cells.above);
        notCertain();
    }

    public void add(TriState nothingAbove, boolean certain) {
        inside += nothingAbove.canBeFalse() ? 1 : 0;
        above += nothingAbove.canBeTrue() ? 1 : 0;
        certainlyInside += certain && nothingAbove.isFalse() ? 1 : 0;
        certainlyAbove += certain && nothingAbove.isTrue() ? 1 : 0;
    }
}
