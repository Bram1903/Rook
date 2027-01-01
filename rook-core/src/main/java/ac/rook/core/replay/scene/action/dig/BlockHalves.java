/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.dig;

import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.block.property.shape.BedPart;
import ac.rook.protocol.world.block.property.shape.DoubleBlockHalf;

import java.util.Optional;

// DoublePlantBlock.preventDropFromBottomPart and BedBlock.playerWillDestroy: in creative this half breaks by an event
// that leaves out the player. Any other half breaks with the block beside it, by an event the player gets too
final class BlockHalves {

    private final RecordedBlocks blocks;

    BlockHalves(RecordedBlocks blocks) {
        this.blocks = blocks;
    }

    // of a block broken in creative
    Optional<BlockPosition> other(BlockPosition position, BlockState broken) {
        if (DoubleBlockHalf.UPPER.equals(broken.get(BlockProperty.DOUBLE_BLOCK_HALF))) {
            return half(position.below(), broken, BlockProperty.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
        }
        Direction facing = broken.get(BlockProperty.FACING);
        if (facing != null && BedPart.FOOT.equals(broken.get(BlockProperty.PART))) {
            return half(position.relative(facing), broken, BlockProperty.PART, BedPart.HEAD);
        }
        return Optional.empty();
    }

    private <T> Optional<BlockPosition> half(
            BlockPosition position, BlockState broken, BlockProperty<T> property, T value) {
        return blocks.at(position)
                .filter(block -> block.type().equals(broken.type()) && value.equals(block.get(property)))
                .map(_ -> position);
    }
}
