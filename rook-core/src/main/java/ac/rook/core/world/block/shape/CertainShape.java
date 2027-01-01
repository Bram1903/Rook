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
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.block.property.shape.WallSide;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class CertainShape {

    private static final int VERTICAL = 1 << Direction.UP.ordinal() | 1 << Direction.DOWN.ordinal();

    private final Map<Changed, Shape> solid = new ConcurrentHashMap<>();

    public Shape of(BlockState state, int changedSides) {
        return solid.computeIfAbsent(new Changed(state, changedSides), CertainShape::calculate);
    }

    private static Shape calculate(Changed changed) {
        BlockState state = changed.state;
        // SlabBlock.getStateForPlacement only adds the other half, ScaffoldingBlock.updateShape only schedules a tick
        if (state.has(BlockProperty.SLAB_TYPE) || state.type().equals(BlockType.SCAFFOLDING)) {
            return CertainOutline.of(state);
        }
        if (!connects(state) && !opens(state, changed.sides)) {
            return CertainOutline.NONE;
        }
        List<BlockState> possible = new ArrayList<>();
        for (BlockState other : state.block().states()) {
            // a server may have left a wall without its post, which it has until something beside it changes
            if (mayBecome(state, other, changed.sides) && (other.equals(state) || !ConnectedSides.lacksPost(other))) {
                possible.add(other);
            }
        }
        return CertainOutline.common(possible);
    }

    // StairBlock, ChestBlock, CrossCollisionBlock, WallBlock and ChorusPlantBlock. No other of them connects and stays
    public static boolean connects(BlockState state) {
        Shape collision = state.collisionShape();
        boolean collides = collision != null && !collision.isEmpty();
        return collides
                && (state.has(BlockProperty.STAIRS_SHAPE)
                        || state.has(BlockProperty.CHEST_TYPE)
                        || state.has(BlockProperty.NORTH)
                        || state.has(BlockProperty.NORTH_WALL));
    }

    // DoorBlock.updateShape may break it with its other half or the block below, TrapDoorBlock never breaks
    private static boolean opens(BlockState state, int changedSides) {
        boolean mayBreak = state.has(BlockProperty.DOUBLE_BLOCK_HALF) && (changedSides & VERTICAL) != 0;
        return state.has(BlockProperty.OPEN) && !mayBreak;
    }

    private static boolean mayBecome(BlockState state, BlockState other, int changedSides) {
        for (BlockProperty<?> property : state.properties()) {
            boolean same = Objects.equals(state.get(property), other.get(property))
                    || changesHeight(state.get(property), other.get(property));
            if (!same && !mayChange(state, property, changedSides)) {
                return false;
            }
        }
        return other.outlineShape() != null;
    }

    // WallBlock.topUpdate and sideUpdate, which never disconnect any other side
    private static boolean changesHeight(@Nullable Object side, @Nullable Object other) {
        return side instanceof WallSide && side != WallSide.NONE && other != WallSide.NONE;
    }

    private static boolean mayChange(BlockState state, BlockProperty<?> property, int changedSides) {
        if (property.equals(BlockProperty.STAIRS_SHAPE) || property.equals(BlockProperty.CHEST_TYPE)) {
            return (changedSides & ~VERTICAL) != 0;
        }
        if (property.equals(BlockProperty.OPEN)) {
            return !state.type().identifier().path().startsWith("iron_"); // BlockSetType.IRON
        }
        if (property.equals(BlockProperty.UP) && state.has(BlockProperty.NORTH_WALL)) {
            return true;
        }
        Direction side = property.equals(BlockProperty.UP) ? Direction.UP : ConnectedSides.of(property);
        return side != null && (changedSides & 1 << side.ordinal()) != 0;
    }

    private record Changed(BlockState state, int sides) {}
}
