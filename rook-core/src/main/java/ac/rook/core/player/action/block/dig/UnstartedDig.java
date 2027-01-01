/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import ac.rook.core.player.action.block.dig.progress.BreakProgress;
import lombok.Getter;

// what the swings since the last break ended may have added to the same block, for which the client sends no start
@Getter
public final class UnstartedDig {

    private final DigPosition position = new DigPosition();
    private final BreakProgress progress = new BreakProgress();
    private boolean blockUnknown;
    private int startSequence;
    private boolean swung;
    private boolean swungAtUnknown;
    private float ofThisTick;

    void swing(int startSequence, DigPosition at, float ofThisTick, boolean blockUnknown) {
        this.startSequence = startSequence;
        position.set(at);
        this.ofThisTick = ofThisTick;
        swungAtUnknown = blockUnknown;
        swung = true;
    }

    void noSwing() {
        swung = false;
    }

    public void mayBeAtBlock(Dig dig) {
        blockUnknown |= swungAtUnknown;
        if (dig.continuesInterrupted()) {
            dig.interrupted().add(ofThisTick);
        } else {
            progress.add(ofThisTick, false);
        }
    }

    void clear() {
        progress.clear();
        blockUnknown = false;
    }
}
