/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.box;

import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.entity.EntityType;

import java.util.Locale;

final class HangingFace {
    private static final double TO_WALL = 0.46875;
    private static final double DEPTH = 0.0625;

    double center(int block, int step) {
        return block + 0.5 - step * TO_WALL;
    }

    Box box(double centerX, double centerY, double centerZ, Direction facing, double width, double height) {
        Axis axis = facing.axis();
        double halfX = (axis == Axis.X ? DEPTH : width) / 2.0;
        double halfY = (axis == Axis.Y ? DEPTH : height) / 2.0;
        double halfZ = (axis == Axis.Z ? DEPTH : width) / 2.0;
        return Box.of(
                centerX - halfX, centerY - halfY, centerZ - halfZ, centerX + halfX, centerY + halfY, centerZ + halfZ);
    }

    IllegalArgumentException rejected(Direction facing) {
        return new IllegalArgumentException("Cannot hang " + EntityType.PAINTING.identifier() + " facing "
                + facing.name().toLowerCase(Locale.ROOT));
    }
}
