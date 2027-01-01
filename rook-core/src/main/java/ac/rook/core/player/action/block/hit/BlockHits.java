/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit;

import ac.rook.core.player.action.aim.hit.TickHits;
import ac.rook.protocol.geometry.direction.Direction;
import lombok.Getter;
import lombok.Setter;

public final class BlockHits extends TickHits<BlockHit> {

    @Getter
    private final DigPick digPick = new DigPick();

    @Getter
    @Setter
    private int unstartedSwings;

    @Getter
    @Setter
    private boolean usedAtBlock;

    public BlockHits() {
        super(BlockHit::new);
    }

    public BlockHit newest() {
        return added(addedCount() - 1);
    }

    public boolean anyUse() {
        for (int index = 0; index < count(); index++) {
            if (get(index).kind() == BlockHit.Kind.USE_ITEM_ON) {
                return true;
            }
        }
        return false;
    }

    public BlockHit take(BlockHit.Kind kind, int x, int y, int z, Direction face, long tick) {
        return next().start(kind, x, y, z, face, tick);
    }
}
