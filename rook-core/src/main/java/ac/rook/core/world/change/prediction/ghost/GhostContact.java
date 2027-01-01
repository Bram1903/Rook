/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.ghost;

import ac.rook.core.math.MutableBox;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;

import java.util.List;

public final class GhostContact {

    private static final double BESIDE = 1.0E-5;

    private final MutableBox player = MutableBox.empty();
    private final MutableBox sides = MutableBox.empty();

    public void moved(AxisAlignedBox now) {
        player.set(now);
        sides.set(
                now.minX() - BESIDE,
                now.minY() + BESIDE,
                now.minZ() - BESIDE,
                now.maxX() + BESIDE,
                now.maxY() + BESIDE,
                now.maxZ() + BESIDE);
    }

    public boolean holdsBack(List<BlockSummary> placed, Box cells) {
        for (int index = 0; index < placed.size(); index++) {
            BlockSummary block = placed.get(index);
            if (collides(block, cells) || slows(block, cells)) {
                return true;
            }
        }
        return false;
    }

    private boolean collides(BlockSummary block, Box cells) {
        return block.mayCollideWith(sides, (int) cells.minX(), (int) cells.minY(), (int) cells.minZ());
    }

    private boolean slows(BlockSummary block, Box cells) {
        return block.mayBe(BlockKind.STUCK.bit())
                && cells.intersects(
                        player.minX(), player.minY(), player.minZ(), player.maxX(), player.maxY(), player.maxZ());
    }
}
