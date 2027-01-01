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

public final class WindChargeBox implements BoxRule {
    private static final float BELOW = 0.15F;

    @Override
    public Box boundingBox(EntityDimensions dimensions, EntityDimensionsContext context, double x, double y, double z) {
        float halfWidth = dimensions.width() / 2.0F;
        return Box.of(
                x - halfWidth, y - BELOW, z - halfWidth, x + halfWidth, y - BELOW + dimensions.height(), z + halfWidth);
    }
}
