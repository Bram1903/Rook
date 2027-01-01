/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.shape;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.collision.BlockFactors;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;

// AbstractBoat.getGroundFriction
final class BoatGround {

    private final BlockRange blocks = new BlockRange();
    private float sum;
    private int count;
    private boolean unknown;

    TriState find(PacketWorld world, MutableBox under, Span friction) {
        friction.clear();
        sum = 0.0F;
        count = 0;
        unknown = false;
        blocks.set(under).withBlocksBelow();
        while (blocks.next()) {
            include(world, world.block(blocks.x(), blocks.y(), blocks.z()), under, friction);
        }
        if (world.moving().shulkerLidMayFill(under).canBeTrue()) {
            unknown = true;
            friction.include(BlockFactors.DEFAULT_FRICTION);
        }
        if (!unknown && count > 0) {
            friction.set(sum / count);
        }
        return count > 0 ? TriState.TRUE : unknown ? TriState.UNKNOWN : TriState.FALSE;
    }

    private void include(PacketWorld world, PossibleBlock block, MutableBox under, Span friction) {
        switch (block) {
            case PossibleBlock.Certain(BlockState state) -> {
                TriState collides = collides(world, state, under);
                if (collides.isTrue()) {
                    sum += state.friction();
                    count++;
                }
                unknown |= collides.isUnknown();
                include(state, collides, friction);
            }
            case PossibleBlock.Either(BlockState first, BlockState second) -> {
                TriState firstCollides = collides(world, first, under);
                TriState secondCollides = collides(world, second, under);
                unknown |= firstCollides.or(secondCollides).canBeTrue();
                include(first, firstCollides, friction);
                include(second, secondCollides, friction);
            }
            case PossibleBlock.Unknown possible -> {
                if (CollisionShapes.mayCollide(possible, blocks.x(), blocks.y(), blocks.z(), under)) {
                    unknown = true;
                    friction.include(BlockFactors.DEFAULT_FRICTION).include(BlockFactors.MAX_FRICTION);
                }
            }
        }
    }

    private static void include(BlockState state, TriState collides, Span friction) {
        if (collides.canBeTrue()) {
            friction.include(state.friction());
        }
    }

    private TriState collides(PacketWorld world, BlockState state, MutableBox under) {
        return BlockType.LILY_PAD.equals(state.type())
                ? TriState.FALSE
                : CollisionShapes.collides(world, state, blocks.x(), blocks.y(), blocks.z(), under);
    }
}
