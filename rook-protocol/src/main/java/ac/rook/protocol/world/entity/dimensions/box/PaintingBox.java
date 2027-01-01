/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.box;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;

// a side of even length moves the centre half a block left and up, since the block hung on is then not its middle
public final class PaintingBox implements BoxRule {
    private final HangingFace face = new HangingFace();

    @Override
    public Box boundingBox(EntityDimensions dimensions, EntityDimensionsContext context, double x, double y, double z) {
        Direction facing = context.direction();
        if (facing.isVertical()) {
            throw face.rejected(facing);
        }
        int width = context.paintingWidth();
        int height = context.paintingHeight();
        double alongWall = offset(width);
        Direction left = facing.counterClockwise();
        double centerX = face.center((int) Math.floor(x), facing.stepX()) + alongWall * left.stepX();
        double centerY = (int) Math.floor(y) + 0.5 + offset(height);
        double centerZ = face.center((int) Math.floor(z), facing.stepZ()) + alongWall * left.stepZ();
        return face.box(centerX, centerY, centerZ, facing, width, height);
    }

    private static double offset(int size) {
        return size % 2 == 0 ? 0.5 : 0.0;
    }
}
