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

public final class InteractionSize implements StateRule {
    private static final float DEFAULT_SIZE = 1.0F;
    private static final float EYE_HEIGHT_FACTOR = 0.85F;

    @Override
    public EntityDimensions dimensions(EntityDimensions inDefaultState, Pose pose, EntityDimensionsContext context) {
        float width = context.interactionWidth();
        float height = context.interactionHeight();
        if (width == DEFAULT_SIZE && height == DEFAULT_SIZE) {
            return inDefaultState;
        }
        return inDefaultState.resized(width, height, height * EYE_HEIGHT_FACTOR);
    }
}
