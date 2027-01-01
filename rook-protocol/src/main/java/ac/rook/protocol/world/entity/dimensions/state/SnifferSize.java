/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.state;

import ac.rook.protocol.world.entity.data.field.animal.SnifferState;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;

public final class SnifferSize implements StateRule {
    private static final EntityDimensions ADULT = EntityDimensions.scalable(1.9F, 1.75F - 0.4F, 0.81F);
    private static final EntityDimensions BABY = ADULT.scaled(0.5F);

    @Override
    public EntityDimensions dimensions(EntityDimensions inDefaultState, Pose pose, EntityDimensionsContext context) {
        if (!context.snifferState().equals(SnifferState.DIGGING) || pose.equals(Pose.SLEEPING)) {
            return inDefaultState;
        }
        return context.baby() ? BABY : ADULT;
    }
}
