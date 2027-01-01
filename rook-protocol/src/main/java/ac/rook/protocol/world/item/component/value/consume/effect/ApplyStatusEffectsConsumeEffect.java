/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.consume.effect;

import ac.rook.protocol.world.item.component.value.effect.MobEffectInstance;

import java.util.List;

public record ApplyStatusEffectsConsumeEffect(List<MobEffectInstance> effects, float probability)
        implements ConsumeEffect {
    public ApplyStatusEffectsConsumeEffect {
        effects = List.copyOf(effects);
    }
}
