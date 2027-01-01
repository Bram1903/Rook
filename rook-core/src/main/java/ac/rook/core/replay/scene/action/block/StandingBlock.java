/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.block;

import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockState;

// Entity.getOnPos, where a player at an edge stands on the nearest block they touch
public final class StandingBlock {

    private static final double HALF_WIDTH = 0.3;
    private static final double BELOW = 1.0E-5;
    private static final double SOUND_BELOW = 0.2; // Entity.getOnPosLegacy

    private final RecordedBlocks blocks;

    public StandingBlock(RecordedBlocks blocks) {
        this.blocks = blocks;
    }

    public BlockPosition under(EntityPosition player) {
        BlockPosition below = BlockPosition.containing(player.x(), player.y() - BELOW, player.z());
        BlockPosition nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (int x = BlockPosition.floor(player.x() - HALF_WIDTH);
                x <= BlockPosition.floor(player.x() + HALF_WIDTH);
                x++) {
            for (int z = BlockPosition.floor(player.z() - HALF_WIDTH);
                    z <= BlockPosition.floor(player.z() + HALF_WIDTH);
                    z++) {
                BlockPosition block = new BlockPosition(x, below.y(), z);
                double distance = block.center().distanceToSquared(player.x(), player.y(), player.z());
                if (distance < nearestDistance && isSolid(block)) {
                    nearest = block;
                    nearestDistance = distance;
                }
            }
        }
        return nearest != null ? nearest : below;
    }

    public BlockPosition soundBlock(EntityPosition player, BlockPosition standsOn) {
        return new BlockPosition(standsOn.x(), BlockPosition.floor(player.y() - SOUND_BELOW), standsOn.z());
    }

    private boolean isSolid(BlockPosition block) {
        return blocks.at(block).filter(BlockState::blocksMotion).isPresent();
    }
}
