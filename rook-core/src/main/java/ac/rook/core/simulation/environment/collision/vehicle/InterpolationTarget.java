/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.vehicle;

import ac.rook.core.math.Area;
import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;

// where an interpolation ends, which InterpolationHandler.interpolate moves as the mount itself was
final class InterpolationTarget {

    private static final Direction[] HORIZONTAL = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
    private static final double SAME_PLACE = 1.0E-7;
    private static final double TOUCHING = 0.001;
    private static final int MAX_PARTS = 64; // of a mount left almost no height, which no wall is known to stop

    private final BlockCollisionQuery collisionQuery;
    private final Area moved = new Area();
    private final MutableBox beside = MutableBox.empty();

    InterpolationTarget(BlockCollisionQuery collisionQuery) {
        this.collisionQuery = collisionQuery;
    }

    // a wall that stopped the mount is no further from the target
    Area moved(MutableBox mount, MutableBox target, Area motion, double stepHeight) {
        moved.set(motion);
        for (Direction side : HORIZONTAL) {
            if (face(side, target) <= face(side, mount) + SAME_PLACE && isStopped(side, mount, motion, stepHeight)) {
                Span along = side.axis() == Axis.X ? moved.x() : moved.z();
                double min = side.stepX() + side.stepZ() > 0 ? along.min() : Math.max(along.min(), 0.0);
                double max = side.stepX() + side.stepZ() > 0 ? Math.min(along.max(), 0.0) : along.max();
                along.set(Math.min(min, 0.0), Math.max(max, 0.0));
            }
        }
        return moved;
    }

    private boolean isStopped(Direction side, MutableBox mount, Area motion, double stepHeight) {
        double part = (mount.maxY() - mount.minY()) / 2.0;
        double highest = Math.max(motion.y().max(), 0.0) + stepHeight;
        double height = Math.min(motion.y().min(), 0.0);
        if (part <= 0.0 || !((highest - height) / part <= MAX_PARTS)) {
            return false;
        }
        while (height < highest) {
            if (!isStopped(side, mount, motion, height, height + part)) {
                return false;
            }
            height += part;
        }
        return true;
    }

    private boolean isStopped(Direction side, MutableBox mount, Area motion, double lowest, double highest) {
        boolean alongX = side.axis() == Axis.X;
        Span across = alongX ? motion.z() : motion.x();
        double before = Math.max(across.max(), 0.0);
        double behind = Math.min(across.min(), 0.0);
        beside.set(
                mount.minX() + (alongX ? 0.0 : before),
                mount.minY() + highest,
                mount.minZ() + (alongX ? before : 0.0),
                mount.maxX() + (alongX ? 0.0 : behind),
                mount.maxY() + lowest,
                mount.maxZ() + (alongX ? behind : 0.0));
        if (beside.minX() >= beside.maxX() || beside.minZ() >= beside.maxZ()) {
            return false;
        }
        if (!collisionQuery.fits(beside).isTrue()) {
            return false;
        }
        beside.expandTowards(side.stepX() * TOUCHING, 0.0, side.stepZ() * TOUCHING);
        return collisionQuery.fits(beside).isFalse();
    }

    private static double face(Direction side, MutableBox box) {
        return switch (side) {
            case EAST -> box.maxX();
            case WEST -> -box.minX();
            case SOUTH -> box.maxZ();
            default -> -box.minZ();
        };
    }
}
