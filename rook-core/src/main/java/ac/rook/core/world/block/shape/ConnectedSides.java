/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block.shape;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.block.property.shape.WallSide;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public final class ConnectedSides {

    private static final Map<BlockProperty<?>, Direction> SIDES = Map.ofEntries(
            Map.entry(BlockProperty.NORTH, Direction.NORTH),
            Map.entry(BlockProperty.EAST, Direction.EAST),
            Map.entry(BlockProperty.SOUTH, Direction.SOUTH),
            Map.entry(BlockProperty.WEST, Direction.WEST),
            Map.entry(BlockProperty.DOWN, Direction.DOWN),
            Map.entry(BlockProperty.NORTH_WALL, Direction.NORTH),
            Map.entry(BlockProperty.EAST_WALL, Direction.EAST),
            Map.entry(BlockProperty.SOUTH_WALL, Direction.SOUTH),
            Map.entry(BlockProperty.WEST_WALL, Direction.WEST));

    private ConnectedSides() {}

    static @Nullable Direction of(BlockProperty<?> property) {
        return SIDES.get(property);
    }

    public static boolean isOpen(BlockState state, Direction side) {
        return switch (side) {
            case NORTH -> isOpen(state, BlockProperty.NORTH_WALL, BlockProperty.NORTH);
            case EAST -> isOpen(state, BlockProperty.EAST_WALL, BlockProperty.EAST);
            case SOUTH -> isOpen(state, BlockProperty.SOUTH_WALL, BlockProperty.SOUTH);
            case WEST -> isOpen(state, BlockProperty.WEST_WALL, BlockProperty.WEST);
            case UP, DOWN -> false;
        };
    }

    private static boolean isOpen(BlockState state, BlockProperty<WallSide> ofWall, BlockProperty<Boolean> ofOther) {
        return state.get(ofWall) == WallSide.NONE || Boolean.FALSE.equals(state.get(ofOther));
    }

    // FenceBlock.connectsTo, WallBlock.connectsTo and IronBarsBlock.attachsTo
    private static boolean joins(BlockState state, BlockState adjacent) {
        return Shape.FULL_BLOCK.equals(adjacent.collisionShape())
                || hasSides(adjacent)
                        && isFence(state) == isFence(adjacent)
                        && isNetherFence(state) == isNetherFence(adjacent);
    }

    public static boolean isWronglyOpen(BlockState state, BlockState adjacent, Direction side) {
        return isOpen(state, side) && joins(state, adjacent);
    }

    public static boolean isWronglyJoined(BlockState state, BlockState adjacent, Direction side) {
        if (!hasSides(state) || isOpen(state, side)) {
            return false;
        }
        Shape collider = adjacent.collisionShape();
        return collider != null && collider.isEmpty() || hasSides(adjacent) && !joins(state, adjacent);
    }

    private static boolean hasSides(BlockState state) {
        return state.has(BlockProperty.NORTH) || state.has(BlockProperty.NORTH_WALL);
    }

    private static boolean isFence(BlockState state) {
        return state.type().identifier().path().endsWith("_fence");
    }

    // FenceBlock.isSameFence, the one fence that is not of wood
    private static boolean isNetherFence(BlockState state) {
        return state.type().identifier().path().equals("nether_brick_fence");
    }

    // WallBlock.shouldRaisePost
    public static boolean lacksPost(BlockState wall) {
        if (!wall.has(BlockProperty.NORTH_WALL) || Boolean.TRUE.equals(wall.get(BlockProperty.UP))) {
            return false;
        }
        boolean north = connected(wall, BlockProperty.NORTH_WALL);
        boolean east = connected(wall, BlockProperty.EAST_WALL);
        return north != connected(wall, BlockProperty.SOUTH_WALL)
                || east != connected(wall, BlockProperty.WEST_WALL)
                || !north && !east;
    }

    private static boolean connected(BlockState wall, BlockProperty<WallSide> side) {
        return wall.get(side) != WallSide.NONE;
    }
}
