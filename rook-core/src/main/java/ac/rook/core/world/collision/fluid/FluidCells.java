/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.collision.FeetBlocks;
import ac.rook.core.world.collision.fluid.bubble.BubbleColumns;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.level.material.Fluid;

import java.util.function.Predicate;

final class FluidCells {

    private static final int MAX_CELLS = 64;
    private static final double STABLE = 0.5; // LiquidBlock.SHAPE_STABLE

    private static final Predicate<BlockState> PUSHES_UP = state -> state.get(BlockProperty.DRAG) == Boolean.FALSE;
    private static final Predicate<BlockState> PULLS_DOWN = state -> state.get(BlockProperty.DRAG) == Boolean.TRUE;

    private final BlockRange blocks = new BlockRange();
    private final BlockRange certain = new BlockRange();
    private final PacketWorld world;
    private final FeetBlocks.Cell hasFluid = this::hasFluid;
    private final FeetBlocks.Cell hasLava = this::hasLava;
    private final FeetBlocks.Cell hasWater = this::hasWater;

    FluidCells(PacketWorld world) {
        this.world = world;
    }

    TriState fluidAt(double x, double y, double z) {
        return FeetBlocks.match(x, y, z, hasFluid);
    }

    TriState lavaAt(double x, double y, double z) {
        return FeetBlocks.match(x, y, z, hasLava);
    }

    TriState waterAt(double x, double y, double z) {
        return FeetBlocks.match(x, y, z, hasWater);
    }

    // LiquidBlock.getCollisionShape, for what stands on lava
    TriState stableLavaWithin(MutableBox box, double reach) {
        double highest = box.minY() - STABLE + SentPosition.THRESHOLD;
        TriState found = TriState.FALSE;
        blocks.set(box.minX(), highest - reach, box.minZ(), box.maxX(), highest, box.maxZ());
        while (blocks.next() && !found.isTrue()) {
            int y = blocks.y();
            if (y <= highest && y >= highest - reach) {
                found = found.or(hasStableLava(blocks.x(), y, blocks.z()));
            }
        }
        return found;
    }

    private TriState hasStableLava(int x, int y, int z) {
        TriState source = world.block(x, y, z)
                .matches(state -> Fluid.LAVA.equals(state.fluidState().type())
                        && state.fluidState().isSource());
        return source.and(hasLava(x, y + 1, z).not());
    }

    void findBubbleColumns(MutableBox box, MutableBox certainlyIn, BubbleColumns into) {
        if (BlockArea.tooLarge(box)) {
            into.up().uncertain(MAX_CELLS);
            into.down().uncertain(MAX_CELLS);
            return;
        }
        certain.set(certainlyIn);
        blocks.set(box);
        while (blocks.next()) {
            addBubbleColumn(blocks.x(), blocks.y(), blocks.z(), into);
        }
    }

    private void addBubbleColumn(int x, int y, int z, BubbleColumns into) {
        PossibleBlock block = world.block(x, y, z);
        TriState up = block.matches(BlockType.BUBBLE_COLUMN, PUSHES_UP);
        TriState down = block.matches(BlockType.BUBBLE_COLUMN, PULLS_DOWN);
        if (up.or(down).isFalse()) {
            return;
        }
        TriState nothingAbove = nothingIn(world.block(x, y + 1, z));
        boolean touched = certain.contains(x, y, z);
        if (up.canBeTrue()) {
            into.up().add(nothingAbove, touched && up.isTrue());
        }
        if (down.canBeTrue()) {
            into.down().add(nothingAbove, touched && down.isTrue());
        }
    }

    private TriState hasFluid(int x, int y, int z) {
        return world.block(x, y, z).matches(state -> !state.fluidState().isEmpty());
    }

    private TriState hasLava(int x, int y, int z) {
        return world.block(x, y, z)
                .matches(state -> Fluid.LAVA.equals(state.fluidState().type()));
    }

    private TriState hasWater(int x, int y, int z) {
        return world.block(x, y, z)
                .matches(state -> Fluid.WATER.equals(state.fluidState().type()));
    }

    // BubbleColumnBlock.entityInside, before 1.21.5 only air
    private static TriState nothingIn(PossibleBlock block) {
        TriState air = block.matches(BlockState::isAir);
        return air.isTrue() ? air : air.or(block.matches(FluidCells::isOpen).and(TriState.UNKNOWN));
    }

    private static boolean isOpen(BlockState state) {
        return state.fluidState().isEmpty() && CollisionShapes.boxes(state).isEmpty();
    }
}
