/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world;

import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.block.ShapeUpdate;
import ac.rook.core.world.block.shape.CertainOutline;
import ac.rook.core.world.block.shape.ConnectedSides;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.block.property.shape.ChestType;
import ac.rook.protocol.world.block.property.shape.StairsShape;

// what certainly stops a look at a block, beside the ones the client set ahead of the server too
final class PredictedOutline {

    private static final Direction[] SIDES = Direction.values();
    private static final int EVERY_SIDE = (1 << SIDES.length) - 1;

    private final PacketWorld world;
    private final BlockView view;
    private final BlockKinds kinds;

    PredictedOutline(PacketWorld world, BlockView view) {
        this.world = world;
        this.view = view;
        this.kinds = world.kinds();
    }

    Shape of(PossibleBlock block, int x, int y, int z) {
        return switch (block) {
            case PossibleBlock.Certain(BlockState state) -> CertainOutline.of(state);
            case PossibleBlock.Either(BlockState first, BlockState second) ->
                CertainOutline.common(CertainOutline.of(first), CertainOutline.of(second));
            case PossibleBlock.Unknown unknown -> {
                ShapeUpdate update = unknown.shapeUpdate();
                if (update != null && view.covers(x, y, z)) {
                    BlockState before = kinds.state(update.stateId());
                    yield kinds.certainShape(before, update.sides() | changedSides(before, x, y, z));
                }
                Shape solid = unknown.certainOutline();
                yield solid.isEmpty() ? certainShape(unknown, x, y, z) : solid;
            }
        };
    }

    private Shape certainShape(PossibleBlock.Unknown block, int x, int y, int z) {
        if (!view.covers(x, y, z)
                || view.forLook() && world.predictions().mayKeepReplaced(x, y, z)
                || !(world.serverBlock(x, y, z) instanceof PossibleBlock.Certain(BlockState sent))
                || !block.isOnly(sent.type())) {
            return CertainOutline.NONE;
        }
        return kinds.certainShape(sent, changedSides(sent, x, y, z));
    }

    private int changedSides(BlockState state, int x, int y, int z) {
        StairsShape stairs = state.get(BlockProperty.STAIRS_SHAPE);
        ChestType chest = state.get(BlockProperty.CHEST_TYPE);
        // a server may have left it joined to nothing, and the client takes it apart as anything beside it changes
        if (stairs != null && mayStraighten(state, stairs, x, y, z) || chest != null && chest != ChestType.SINGLE) {
            return EVERY_SIDE;
        }
        int changed = 0;
        for (Direction side : SIDES) {
            PossibleBlock adjacent = view.block(x + side.stepX(), y + side.stepY(), z + side.stepZ());
            boolean sameConnection = adjacent instanceof PossibleBlock.Certain
                    || adjacent instanceof PossibleBlock.Unknown unknown
                            && unknown.isOnly(state.type())
                            && !(view.forLook() && ConnectedSides.isOpen(state, side))
                    || stairs != null && !adjacent.mayBe(PredictedOutline::isStairs);
            changed |= sameConnection ? 0 : 1 << side.ordinal();
        }
        return changed;
    }

    // StairBlock.getStairsShape, bent by the stairs behind them or in front of them
    private boolean mayStraighten(BlockState state, StairsShape stairs, int x, int y, int z) {
        Direction facing = state.get(BlockProperty.FACING);
        Direction bentBy = switch (stairs) {
            case STRAIGHT -> null;
            case INNER_LEFT, INNER_RIGHT -> facing.opposite();
            case OUTER_LEFT, OUTER_RIGHT -> facing;
        };
        return bentBy != null
                && view.block(x + bentBy.stepX(), y, z + bentBy.stepZ()).mayBe(type -> !isStairs(type));
    }

    // StairBlock.isStairs, which bends to no other block
    private static boolean isStairs(BlockType type) {
        return type.identifier().path().endsWith("_stairs");
    }

    interface BlockView {

        PossibleBlock block(int x, int y, int z);

        boolean covers(int x, int y, int z);

        // a look allows for more shapes than a put back, which would let clicks climb a wall
        boolean forLook();
    }
}
