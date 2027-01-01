/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.box;

import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;

public final class LeashKnotBox implements BoxRule {
    private static final double HALF_WIDTH = 0.1875;
    private static final double ABOVE_BLOCK = 0.375;
    private static final double HEIGHT = 0.5;

    @Override
    public Box boundingBox(EntityDimensions dimensions, EntityDimensionsContext context, double x, double y, double z) {
        double centerX = (int) Math.floor(x) + 0.5;
        double bottom = (int) Math.floor(y) + ABOVE_BLOCK;
        double centerZ = (int) Math.floor(z) + 0.5;
        return Box.of(
                centerX - HALF_WIDTH,
                bottom,
                centerZ - HALF_WIDTH,
                centerX + HALF_WIDTH,
                bottom + HEIGHT,
                centerZ + HALF_WIDTH);
    }
}
