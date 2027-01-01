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

public final class CubeSize implements StateRule {

    @Override
    public EntityDimensions dimensions(EntityDimensions inDefaultState, Pose pose, EntityDimensionsContext context) {
        return inDefaultState.scaled(context.size());
    }
}
