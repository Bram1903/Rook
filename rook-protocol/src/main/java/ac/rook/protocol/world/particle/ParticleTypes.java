/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle;

import ac.rook.protocol.registry.Identifier;

interface ParticleTypes {
    ParticleType BLOCK = of("block");
    ParticleType BLOCKDUST = of("blockdust");
    ParticleType BLOCK_CRUMBLE = of("block_crumble");
    ParticleType BLOCK_MARKER = of("block_marker");
    ParticleType BUBBLE_COLUMN_UP = of("bubble_column_up");
    ParticleType CAMPFIRE_COSY_SMOKE = of("campfire_cosy_smoke");
    ParticleType CAMPFIRE_SIGNAL_SMOKE = of("campfire_signal_smoke");
    ParticleType CURRENT_DOWN = of("current_down");
    ParticleType DRAGON_BREATH = of("dragon_breath");
    ParticleType DUST = of("dust");
    ParticleType DUST_COLOR_TRANSITION = of("dust_color_transition");
    ParticleType DUST_PILLAR = of("dust_pillar");
    ParticleType EFFECT = of("effect");
    ParticleType ENTITY_EFFECT = of("entity_effect");
    ParticleType EXPLOSION = of("explosion");
    ParticleType FALLING_DUST = of("falling_dust");
    ParticleType FLASH = of("flash");
    ParticleType GEYSER = of("geyser");
    ParticleType GEYSER_BASE = of("geyser_base");
    ParticleType GEYSER_PLUME = of("geyser_plume");
    ParticleType GEYSER_POOF = of("geyser_poof");
    ParticleType INSTANT_EFFECT = of("instant_effect");
    ParticleType ITEM = of("item");
    ParticleType SCULK_CHARGE = of("sculk_charge");
    ParticleType SHRIEK = of("shriek");
    ParticleType SMOKE = of("smoke");
    ParticleType TINTED_LEAVES = of("tinted_leaves");
    ParticleType TRAIL = of("trail");
    ParticleType VIBRATION = of("vibration");

    private static ParticleType of(String identifier) {
        return new ParticleType(Identifier.parse(identifier));
    }
}
