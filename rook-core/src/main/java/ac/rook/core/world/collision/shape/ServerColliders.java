/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.shape;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.layout.Offset;

import java.util.ArrayList;
import java.util.List;

// what stops a move among the blocks the server sent, one that is not known as a full block
public final class ServerColliders {

    private static final double PRECISION = CollisionShapes.PRECISION;

    private final PacketWorld world;
    private final BlockRange blocks = new BlockRange();
    private final List<Box> boxes = new ArrayList<>();

    public ServerColliders(PacketWorld world) {
        this.world = world;
    }

    public boolean collect(MutableBox area) {
        boxes.clear();
        if (BlockArea.tooLarge(area)) {
            return false;
        }
        blocks.set(area).withBlocksBelow();
        while (blocks.next()) {
            add(world.serverBlock(blocks.x(), blocks.y(), blocks.z()));
        }
        return true;
    }

    public List<Box> boxes() {
        return boxes;
    }

    private void add(PossibleBlock block) {
        switch (block) {
            case PossibleBlock.Certain(BlockState state) -> add(state);
            case PossibleBlock.Either(BlockState first, BlockState second) -> {
                add(first);
                add(second);
            }
            case PossibleBlock.Unknown(List<BlockSummary> oneOf) -> {
                if (oneOf == null) {
                    add(Shape.FULL_BLOCK, 0.0, 0.0, 0.0);
                    return;
                }
                for (BlockSummary each : oneOf) {
                    add(each.anyState());
                }
            }
        }
    }

    private void add(BlockState state) {
        Shape shape = CollisionShapes.maxShape(world, state);
        Offset offset = state.offset();
        if (offset == null || !offset.movesCollisionShape()) {
            add(shape, 0.0, 0.0, 0.0);
            return;
        }
        int x = blocks.x();
        int z = blocks.z();
        add(shape, offset.x(x, z), offset.y(x, z), offset.z(x, z));
    }

    private void add(Shape shape, double x, double y, double z) {
        for (Box part : shape.boxes()) {
            boxes.add(part.move(blocks.x() + x, blocks.y() + y, blocks.z() + z));
        }
    }

    // Shapes.collide along each axis
    public double collideX(AxisAlignedBox box, double motion) {
        double allowed = motion;
        for (Box part : boxes) {
            if (overlaps(box.minY(), box.maxY(), part.minY(), part.maxY())
                    && overlaps(box.minZ(), box.maxZ(), part.minZ(), part.maxZ())) {
                allowed = stop(allowed, box.minX(), box.maxX(), part.minX(), part.maxX());
            }
        }
        return allowed;
    }

    public double collideY(AxisAlignedBox box, double motion) {
        double allowed = motion;
        for (Box part : boxes) {
            if (overlaps(box.minX(), box.maxX(), part.minX(), part.maxX())
                    && overlaps(box.minZ(), box.maxZ(), part.minZ(), part.maxZ())) {
                allowed = stop(allowed, box.minY(), box.maxY(), part.minY(), part.maxY());
            }
        }
        return allowed;
    }

    public double collideZ(AxisAlignedBox box, double motion) {
        double allowed = motion;
        for (Box part : boxes) {
            if (overlaps(box.minX(), box.maxX(), part.minX(), part.maxX())
                    && overlaps(box.minY(), box.maxY(), part.minY(), part.maxY())) {
                allowed = stop(allowed, box.minZ(), box.maxZ(), part.minZ(), part.maxZ());
            }
        }
        return allowed;
    }

    private static boolean overlaps(double min, double max, double partMin, double partMax) {
        return max - PRECISION > partMin && min + PRECISION < partMax;
    }

    private static double stop(double motion, double min, double max, double partMin, double partMax) {
        if (Math.abs(motion) < PRECISION) {
            return 0.0;
        }
        double gap = motion > 0.0 ? partMin - max : partMax - min;
        if (motion > 0.0) {
            return gap >= -PRECISION ? Math.min(motion, gap) : motion;
        }
        return gap <= PRECISION ? Math.max(motion, gap) : motion;
    }
}
