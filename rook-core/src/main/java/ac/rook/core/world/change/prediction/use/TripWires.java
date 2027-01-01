/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.change.prediction.PredictedChange;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;

// TripWireHookBlock.setPlacedBy, calculateState, TripWireBlock.updateShape
final class TripWires {

    private static final int MAX_DISTANCE = 41; // TripWireHookBlock.WIRE_DIST_MAX, not included
    private static final Direction[] FACINGS = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};

    private final PacketWorld world;
    private final Predictions predictions;

    TripWires(PacketWorld world, Predictions predictions) {
        this.world = world;
        this.predictions = predictions;
    }

    // BlockPlaceContext.getClickedPos
    public void useItemOn(BlockPosition clicked, BlockPosition against, int sequence) {
        for (Direction facing : FACINGS) {
            predict(clicked, facing, sequence);
            predict(against, facing, sequence);
        }
    }

    private void predict(BlockPosition placed, Direction facing, int sequence) {
        int reach = 0;
        for (int distance = 1; distance <= MAX_DISTANCE; distance++) {
            TriState hook =
                    hook(placed.x() + facing.stepX() * distance, placed.y(), placed.z() + facing.stepZ() * distance);
            if (hook.canBeTrue()) {
                reach = distance;
            }
            if (hook.isTrue()) {
                break;
            }
        }
        if (reach > 0) {
            int endX = placed.x() + facing.stepX() * reach;
            int endZ = placed.z() + facing.stepZ() * reach;
            Box line = Box.of(placed.x(), placed.y(), placed.z(), endX, placed.y(), endZ)
                    .expandTowards(1.0, 1.0, 1.0);
            predictions.predict(line, sequence, PredictedChange.changedOnly(line));
        }
    }

    private TriState hook(int x, int y, int z) {
        TriState hook = world.block(x, y, z).matches(TripWires::isHook);
        return hook.isUnknown() && world.loaded(x >> 4, z >> 4).isFalse() ? TriState.FALSE : hook;
    }

    private static boolean isHook(BlockState state) {
        return state.type().equals(BlockType.TRIPWIRE_HOOK);
    }
}
