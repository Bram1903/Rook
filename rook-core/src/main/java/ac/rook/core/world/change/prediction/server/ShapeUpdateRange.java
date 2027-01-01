/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.server;

import ac.rook.core.math.BlockRange;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.block.shape.ConnectedSides;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.block.property.shape.StairsShape;

// BlockBehaviour.updateShape: a block that may take another shape as the one beside it changes, and so on along the
// line. WallBlock.shouldRaisePost also goes down a column of walls
public final class ShapeUpdateRange {

    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final int MAX_BLOCKS = 4; // as far as anyone reaches before the ack

    private final ServerBlocks serverBlocks;
    private final BlockRange around = new BlockRange();

    public ShapeUpdateRange(ServerBlocks serverBlocks) {
        this.serverBlocks = serverBlocks;
    }

    public Box withAdjacentBlocks(Box blocks) {
        Box line = blocks;
        for (int count = 0; count < MAX_BLOCKS; count++) {
            Box longer = withNextBlocks(line);
            if (longer.equals(line)) {
                return line;
            }
            line = longer;
        }
        return line;
    }

    private Box withNextBlocks(Box line) {
        Box longer = line;
        around.set(
                line.minX() - 1.0, line.minY() - 1.0, line.minZ() - 1.0, line.maxX(), line.maxY() - 1.0, line.maxZ());
        while (around.next()) {
            int x = around.x();
            int y = around.y();
            int z = around.z();
            boolean changes = y < line.minY()
                    ? line.contains(x, y + 1.0, z) && isBelowWall(x, y, z)
                    : !line.contains(x, y, z) && mayTakeAnotherShape(x, y, z);
            if (changes) {
                longer = longer.minmax(new Box(x, y, z, x + 1, y + 1, z + 1));
            }
        }
        return longer;
    }

    private boolean isBelowWall(int x, int y, int z) {
        return mayBeWall(x, y, z) && mayBeWall(x, y + 1, z);
    }

    private boolean mayBeWall(int x, int y, int z) {
        return serverBlocks.at(x, y, z).mayBe(type -> type.identifier().path().endsWith("_wall"));
    }

    // only stairs at a corner, and a block that a server left other than its neighbours make it
    private boolean mayTakeAnotherShape(int x, int y, int z) {
        if (!(serverBlocks.at(x, y, z) instanceof PossibleBlock.Certain(BlockState state))
                || !BlockKinds.connects(state)) {
            return false;
        }
        StairsShape stairs = state.get(BlockProperty.STAIRS_SHAPE);
        if (stairs != null && stairs != StairsShape.STRAIGHT || ConnectedSides.lacksPost(state)) {
            return true;
        }
        for (Direction side : HORIZONTAL) {
            if (serverBlocks.at(x + side.stepX(), y, z + side.stepZ())
                            instanceof PossibleBlock.Certain(BlockState adjacent)
                    && (stairs != null ? isAcross(state, adjacent) : isInconsistent(state, adjacent, side))) {
                return true;
            }
        }
        return false;
    }

    // StairBlock.getStairsShape
    private static boolean isAcross(BlockState stairs, BlockState adjacent) {
        return adjacent.has(BlockProperty.STAIRS_SHAPE)
                && adjacent.get(BlockProperty.FACING).axis()
                        != stairs.get(BlockProperty.FACING).axis();
    }

    private static boolean isInconsistent(BlockState state, BlockState adjacent, Direction side) {
        return ConnectedSides.isWronglyOpen(state, adjacent, side)
                || ConnectedSides.isWronglyJoined(state, adjacent, side);
    }
}
