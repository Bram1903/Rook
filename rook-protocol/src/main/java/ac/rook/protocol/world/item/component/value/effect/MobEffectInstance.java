/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.effect;

import ac.rook.protocol.world.effect.MobEffect;
import org.jspecify.annotations.Nullable;

public record MobEffectInstance(
        MobEffect effect,
        int duration,
        int amplifier,
        boolean ambient,
        boolean visible,
        boolean showIcon,
        @Nullable MobEffectInstance hiddenEffect) {}
