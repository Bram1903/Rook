/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.state;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;

// from 26.2 a shulker on the floor stretches its height and its eyes as it peeks, and only then by its scale
public final class ShulkerSize implements StateRule {

    @Override
    public EntityDimensions dimensions(EntityDimensions inDefaultState, Pose pose, EntityDimensionsContext context) {
        float peekAmount = context.peekAmount();
        if (pose.equals(Pose.SLEEPING) || !context.attachFace().equals(Direction.DOWN) || !(peekAmount > 0.0F)) {
            return inDefaultState;
        }
        return inDefaultState.scaled(1.0F, 1.0F + peekAmount);
    }
}
