/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.push;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.shape.Box;
import org.jspecify.annotations.Nullable;

public final class PutBackQuery {

    private static final double TOUCHING = 1.0E-6; // who only touches a block is not in it
    // who is no deeper in a block that was in the way before the ack only stands against it
    private static final double AT_EDGE = 0.002;

    private final PacketWorld world;
    private final CollisionShapes shapes = new CollisionShapes();
    private final BlockRange blocks = new BlockRange();
    private final MutableBox inside = MutableBox.empty();
    private final MutableBox block = MutableBox.empty();
    private final PossiblePosition possible = new PossiblePosition();

    public PutBackQuery(PacketWorld world) {
        this.world = world;
    }

    public void collect(MutableBox box, MutableBox smallest, Displacement into) {
        into.clear();
        PossiblePosition from = clickedFrom(box, smallest);
        if (from == null) {
            return;
        }
        double x = box.centerX();
        double z = box.centerZ();
        into.x().include(from.minX() - x).include(from.maxX() - x);
        into.y().include(from.minY() - box.minY()).include(from.maxY() - box.minY());
        into.z().include(from.minZ() - z).include(from.maxZ() - z);
    }

    public @Nullable PossiblePosition clickedFrom(MutableBox box) {
        return clickedFrom(box, box);
    }

    // ClientLevel.syncBlockState, null where it puts nobody back. The smallest it may be is certainly in a block
    private @Nullable PossiblePosition clickedFrom(MutableBox box, MutableBox smallest) {
        if (!world.predictions().anyEnding()) {
            return null;
        }
        possible.clear();
        if (BlockArea.tooLarge(inside.set(box).deflate(CollisionShapes.PRECISION))) {
            return null;
        }
        blocks.set(inside);
        while (blocks.next()) {
            Box from = world.predictions().snapsBackTo(blocks.x(), blocks.y(), blocks.z());
            if (from != null && mayCollideAfterAck(box, smallest)) {
                possible.include(from.minX(), from.minY(), from.minZ());
                possible.include(from.maxX(), from.maxY(), from.maxZ());
            }
        }
        return possible.isInverted() ? null : possible;
    }

    private boolean mayCollideAfterAck(MutableBox box, MutableBox smallest) {
        if (world.predictions().replacedAfterAck(blocks.x(), blocks.y(), blocks.z())) {
            return true;
        }
        // ClientLevel.syncBlockState puts back by the block the server sent, also where no chunk holds it
        if (!world.hasChunksAt(blocks.x(), blocks.z(), blocks.x(), blocks.z()).isTrue()) {
            return true;
        }
        if (shapes.collidesOnServer(world, inBlock(box, AT_EDGE)).canBeTrue()) {
            return true;
        }
        if (!shapes.collidesOnServer(world, inBlock(box, TOUCHING)).canBeTrue()) {
            return false;
        }
        inBlock(smallest, TOUCHING);
        return !shapes.collidesBeforeAck(world, inside).isTrue() && !inSolidBeforeAck();
    }

    private MutableBox inBlock(MutableBox box, double depth) {
        block.set(blocks.x(), blocks.y(), blocks.z(), blocks.x() + 1.0, blocks.y() + 1.0, blocks.z() + 1.0);
        inside.set(box).deflate(depth);
        inside.intersect(block);
        return inside;
    }

    private boolean inSolidBeforeAck() {
        int x = blocks.x();
        int y = blocks.y();
        int z = blocks.z();
        for (Box solid : world.solidBeforeAck(x, y, z).boxes()) {
            if (inside.intersects(
                    x + solid.minX(),
                    y + solid.minY(),
                    z + solid.minZ(),
                    x + solid.maxX(),
                    y + solid.maxY(),
                    z + solid.maxZ())) {
                return true;
            }
        }
        return false;
    }
}
