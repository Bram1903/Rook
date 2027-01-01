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
import ac.rook.protocol.world.entity.variant.SalmonVariant;

public final class SalmonSize implements StateRule {
    private static final EntityDimensions TYPE = EntityDimensions.scalable(0.7F, 0.4F, 0.26F);
    private static final EntityDimensions SMALL = TYPE.scaled(0.5F);
    private static final EntityDimensions LARGE = TYPE.scaled(1.5F);

    @Override
    public EntityDimensions dimensions(EntityDimensions inDefaultState, Pose pose, EntityDimensionsContext context) {
        SalmonVariant variant = context.salmonVariant();
        if (inDefaultState.fixed() || variant.equals(SalmonVariant.MEDIUM)) {
            return inDefaultState;
        }
        return variant.equals(SalmonVariant.SMALL) ? SMALL : LARGE;
    }
}
