/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity;

import ac.rook.protocol.registry.Identifier;

interface Attributes {
    Attribute AIR_DRAG_MODIFIER = of("air_drag_modifier");
    Attribute ATTACK_DAMAGE = of("attack_damage");
    Attribute ATTACK_SPEED = of("attack_speed");
    Attribute BLOCK_BREAK_SPEED = of("block_break_speed");
    Attribute BLOCK_INTERACTION_RANGE = of("block_interaction_range");
    Attribute BOUNCINESS = of("bounciness");
    Attribute ENTITY_INTERACTION_RANGE = of("entity_interaction_range");
    Attribute FALL_DAMAGE_MULTIPLIER = of("fall_damage_multiplier");
    Attribute FLYING_SPEED = of("flying_speed");
    Attribute FRICTION_MODIFIER = of("friction_modifier");
    Attribute GRAVITY = of("gravity");
    Attribute JUMP_STRENGTH = of("jump_strength");
    Attribute MINING_EFFICIENCY = of("mining_efficiency");
    Attribute MOVEMENT_EFFICIENCY = of("movement_efficiency");
    Attribute MOVEMENT_SPEED = of("movement_speed");
    Attribute SAFE_FALL_DISTANCE = of("safe_fall_distance");
    Attribute SCALE = of("scale");
    Attribute SNEAKING_SPEED = of("sneaking_speed");
    Attribute STEP_HEIGHT = of("step_height");
    Attribute SUBMERGED_MINING_SPEED = of("submerged_mining_speed");
    Attribute WATER_MOVEMENT_EFFICIENCY = of("water_movement_efficiency");

    private static Attribute of(String identifier) {
        return new Attribute(Identifier.parse(identifier));
    }
}
