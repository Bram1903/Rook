/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.dig;

import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockState;
import lombok.Getter;

@Getter
final class RecordedDig {

    private static final int NONE = -1;

    private final BlockPosition position;
    private final BlockState block;
    private int ticks;
    private int shown = NONE;

    RecordedDig(BlockPosition position, BlockState block) {
        this.position = position;
        this.block = block;
    }

    void tick() {
        ticks++;
    }

    boolean show(int cracks) {
        boolean changed = cracks != shown;
        shown = cracks;
        return changed;
    }
}
