/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.state;

import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;

public final class CloudSize implements StateRule {
    private static final float DEFAULT_RADIUS = 3.0F;

    @Override
    public EntityDimensions dimensions(EntityDimensions inDefaultState, Pose pose, EntityDimensionsContext context) {
        float radius = context.radius();
        return radius == DEFAULT_RADIUS
                ? inDefaultState
                : inDefaultState.resized(radius * 2.0F, inDefaultState.height(), inDefaultState.eyeHeight());
    }
}
