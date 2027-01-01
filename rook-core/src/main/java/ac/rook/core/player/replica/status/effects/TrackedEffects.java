/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.effects;

import ac.rook.protocol.world.effect.MobEffect;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

final class TrackedEffects {

    static final List<MobEffect> TRACKED = List.of(
            MobEffect.JUMP_BOOST,
            MobEffect.LEVITATION,
            MobEffect.SLOW_FALLING,
            MobEffect.DOLPHINS_GRACE,
            MobEffect.WEAVING,
            MobEffect.BLINDNESS,
            MobEffect.SPEED,
            MobEffect.SLOWNESS,
            MobEffect.HASTE,
            MobEffect.MINING_FATIGUE,
            MobEffect.CONDUIT_POWER,
            MobEffect.STRENGTH,
            MobEffect.WEAKNESS);

    private static final Map<MobEffect, Integer> INDEXES = IntStream.range(0, TRACKED.size())
            .boxed()
            .collect(Collectors.toUnmodifiableMap(TRACKED::get, index -> index));

    private TrackedEffects() {}

    static int index(MobEffect effect) {
        return INDEXES.getOrDefault(effect, -1);
    }
}
