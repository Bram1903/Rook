/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.effect;

import ac.rook.protocol.registry.Identifier;

interface MobEffects {
    MobEffect BLINDNESS = of("blindness");
    MobEffect CONDUIT_POWER = of("conduit_power");
    MobEffect DOLPHINS_GRACE = of("dolphins_grace");
    MobEffect HASTE = of("haste");
    MobEffect JUMP_BOOST = of("jump_boost");
    MobEffect LEVITATION = of("levitation");
    MobEffect MINING_FATIGUE = of("mining_fatigue");
    MobEffect NIGHT_VISION = of("night_vision");
    MobEffect SLOWNESS = of("slowness");
    MobEffect SLOW_FALLING = of("slow_falling");
    MobEffect SPEED = of("speed");
    MobEffect STRENGTH = of("strength");
    MobEffect WEAKNESS = of("weakness");
    MobEffect WEAVING = of("weaving");

    private static MobEffect of(String identifier) {
        return new MobEffect(Identifier.parse(identifier));
    }
}
