/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.state;

import ac.rook.protocol.world.entity.data.field.animal.fish.PuffState;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;

public final class PufferfishSize implements StateRule {
    private static final EntityDimensions TYPE = EntityDimensions.scalable(0.7F, 0.7F, 0.455F);
    private static final EntityDimensions MID = TYPE.scaled(0.7F);

    @Override
    public EntityDimensions dimensions(EntityDimensions inDefaultState, Pose pose, EntityDimensionsContext context) {
        PuffState puffState = context.puffState();
        if (inDefaultState.fixed() || puffState.equals(PuffState.SMALL)) {
            return inDefaultState;
        }
        return puffState.equals(PuffState.MID) ? MID : TYPE;
    }
}
