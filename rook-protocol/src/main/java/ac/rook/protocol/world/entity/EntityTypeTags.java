/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.tag.TagKey;

public final class EntityTypeTags {
    public static final TagKey<EntityType> CAN_FLOAT_WHILE_RIDDEN = of("can_float_while_ridden");
    public static final TagKey<EntityType> CAN_TURN_IN_BOATS = of("can_turn_in_boats");
    public static final TagKey<EntityType> POWDER_SNOW_WALKABLE_MOBS = of("powder_snow_walkable_mobs");
    public static final TagKey<EntityType> REDIRECTABLE_PROJECTILE = of("redirectable_projectile");

    private EntityTypeTags() {}

    private static TagKey<EntityType> of(String identifier) {
        return new TagKey<>(Identifier.parse(identifier));
    }
}
