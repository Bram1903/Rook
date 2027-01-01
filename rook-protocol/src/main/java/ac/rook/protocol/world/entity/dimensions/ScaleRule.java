/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions;

import ac.rook.protocol.world.entity.EntityType;

public final class ScaleRule {
    private static final float SHULKER_LARGEST = 3.0F;
    private static final float HAPPY_GHAST_LARGEST = 1.0F;
    private static final float ENDER_DRAGON = 1.0F;

    public EntityDimensions scaled(EntityType entityType, EntityDimensions dimensions, double scale) {
        return dimensions.scaled(scale(entityType, scale));
    }

    public float scale(EntityType entityType, double attribute) {
        float scale = (float) attribute;
        if (entityType.equals(EntityType.SHULKER)) {
            return Math.min(scale, SHULKER_LARGEST);
        }
        if (entityType.equals(EntityType.HAPPY_GHAST)) {
            return Math.min(scale, HAPPY_GHAST_LARGEST);
        }
        return entityType.equals(EntityType.ENDER_DRAGON) ? ENDER_DRAGON : scale;
    }
}
