/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.support;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.world.block.BlockType;

// Entity.checkSupportingBlock
public final class SupportQuery {

    private static final double DEPTH = 1.0E-6; // Entity.checkSupportingBlock
    private static final double LAVA_HEIGHT = 0.5; // LiquidBlock.STABLE_SHAPE
    private static final double LARGE = 1.0; // BlockCollisions reads one block beside the box

    private final PacketWorld world;
    private final NearestBlocks nearest = new NearestBlocks();
    private final MutableBox largest = MutableBox.empty();
    private final MutableBox smallest = MutableBox.empty();
    private final MutableBox beside = MutableBox.empty();
    private final BlockRange under = new BlockRange();
    private final BlockRange blocks = new BlockRange();

    public SupportQuery(PacketWorld world) {
        this.world = world;
    }

    public void findArea(SupportedMove move, MovedBox box) {
        updateBoxes(move, box);
        beside.set(largest).expand(move.back()).minmax(largest).inflate(box.unsentReach(), 0.0, box.unsentReach());
        move.support().within(beside);
    }

    private void updateBoxes(SupportedMove move, MovedBox box) {
        double error = move.error();
        double bottom = box.now().minY() - DEPTH - error;
        double top = box.now().minY();
        double sideways = error + (move.stayed() ? MovedBox.COLLIDER_GAP : CollisionShapes.PRECISION);
        largest.set(box.now()).inflate(sideways, 0.0, sideways);
        largest.set(largest.minX(), bottom, largest.minZ(), largest.maxX(), top, largest.maxZ());
        smallest.set(box.smallestNow()).inflate(-sideways, 0.0, -sideways);
        smallest.set(smallest.minX(), bottom, smallest.minZ(), smallest.maxX(), top, smallest.maxZ());
    }

    public void find(SupportedMove move, MovedBox box) {
        SupportingBlocks into = move.support();
        if (!move.certain() || BlockArea.tooLarge(into.area())) {
            return;
        }
        if (!move.onGround()) {
            into.inAir();
            return;
        }
        updateBoxes(move, box);
        if (findNearest(move, into)) {
            into.found(TriState.FALSE);
            return;
        }
        TriState noBlocks = move.supportBefore().onGroundNoBlocks();
        boolean foundBack = false;
        if (!noBlocks.isTrue()) {
            largest.expand(move.back());
            smallest.shrink(move.back());
            foundBack = findNearest(move, into);
        }
        if (foundBack && noBlocks.isFalse()) {
            into.found(TriState.FALSE);
        } else {
            into.found(into.count() == 0 ? TriState.TRUE : TriState.UNKNOWN);
        }
    }

    // CollisionGetter.findSupportingBlock, whether there certainly is one
    private boolean findNearest(SupportedMove move, SupportingBlocks into) {
        nearest.clear();
        under.set(largest).withBlocksBelow();
        blocks.set(beside.set(largest).inflate(LARGE, 0.0, LARGE)).withBlocksBelow();
        while (blocks.next()) {
            PossibleBlock block = world.block(blocks.x(), blocks.y(), blocks.z());
            if (under.contains(blocks.x(), blocks.y(), blocks.z()) || block.mayBe(BlockKinds.LARGE::contains)) {
                include(move, block);
            }
        }
        return nearest.collect(move.to(), into);
    }

    private void include(SupportedMove move, PossibleBlock block) {
        int x = blocks.x();
        int y = blocks.y();
        int z = blocks.z();
        boolean onLava =
                move.mayStandOnLava() && largest.minY() < y + LAVA_HEIGHT && block.mayBe(BlockType.LAVA::equals);
        if (onLava || CollisionShapes.collides(world, block, x, y, z, largest).canBeTrue()) {
            boolean certain =
                    CollisionShapes.collides(world, block, x, y, z, smallest).isTrue();
            nearest.add(x, y, z, certain);
        }
    }
}
