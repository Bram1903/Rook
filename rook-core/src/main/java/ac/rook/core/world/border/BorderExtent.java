/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.border;

import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;

record BorderExtent(double centerX, double centerZ, BorderSize size, int absoluteMaxSize) {

    static final BorderExtent DEFAULT =
            new BorderExtent(0.0, 0.0, new BorderSize(5.999997E7), 29_999_984); // WorldBorder.MAX_SIZE, absoluteMaxSize

    BorderExtent center(double x, double z) {
        return new BorderExtent(x, z, size, absoluteMaxSize);
    }

    BorderExtent size(BorderSize size) {
        return new BorderExtent(centerX, centerZ, size, absoluteMaxSize);
    }

    BorderExtent absoluteMaxSize(int absoluteMaxSize) {
        return new BorderExtent(centerX, centerZ, size, absoluteMaxSize);
    }

    boolean isWithinBounds(double x, double z, boolean largest) {
        return x >= edge(Direction.WEST, largest)
                && x < edge(Direction.EAST, largest)
                && z >= edge(Direction.NORTH, largest)
                && z < edge(Direction.SOUTH, largest);
    }

    // CollisionGetter.borderCollision, for an entity no further past the border than its box is wide
    boolean collides(AxisAlignedBox box, double x, double z, boolean largest) {
        double size = Math.max(1.0, Math.max(box.maxX() - box.minX(), box.maxZ() - box.minZ()));
        boolean close = x >= edge(Direction.WEST, !largest) - size
                && x < edge(Direction.EAST, !largest) + size
                && z >= edge(Direction.NORTH, !largest) - size
                && z < edge(Direction.SOUTH, !largest) + size;
        return close
                && (box.minX() < line(Direction.WEST, largest)
                        || box.maxX() > line(Direction.EAST, largest)
                        || box.minZ() < line(Direction.NORTH, largest)
                        || box.maxZ() > line(Direction.SOUTH, largest));
    }

    boolean mayHaveLineAt(Direction side, double coordinate, double reach) {
        double small = line(side, false);
        double large = line(side, true);
        return Math.min(small, large) - reach <= coordinate && coordinate <= Math.max(small, large) + reach;
    }

    boolean mayEndAt(Direction side, AxisAlignedBox box) {
        return side.axis() == Axis.X
                ? box.minZ() < line(Direction.NORTH, false) || box.maxZ() > line(Direction.SOUTH, false)
                : box.minX() < line(Direction.WEST, false) || box.maxX() > line(Direction.EAST, false);
    }

    // WorldBorder.StaticBorderExtent.updateBox
    double line(Direction side, boolean largest) {
        double edge = edge(side, largest);
        return side == Direction.EAST || side == Direction.SOUTH ? Math.ceil(edge) : Math.floor(edge);
    }

    double edge(Direction side, boolean largest) {
        double halfSize = (largest ? size.max() : size.min()) / 2.0;
        double edge = switch (side) {
            case EAST -> centerX + halfSize;
            case WEST -> centerX - halfSize;
            case SOUTH -> centerZ + halfSize;
            case NORTH -> centerZ - halfSize;
            case UP, DOWN -> throw new IllegalArgumentException("A border has no " + side + " side");
        };
        return Math.clamp(edge, -absoluteMaxSize, absoluteMaxSize);
    }
}
