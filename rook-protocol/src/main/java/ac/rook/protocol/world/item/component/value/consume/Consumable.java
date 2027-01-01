/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.consume;

import ac.rook.protocol.world.item.component.value.consume.effect.ConsumeEffect;
import ac.rook.protocol.world.sound.SoundEvent;
import org.jspecify.annotations.Nullable;

import java.util.List;

public record Consumable(
        float consumeSeconds,
        ItemUseAnimation animation,
        @Nullable SoundEvent sound,
        boolean hasConsumeParticles,
        List<ConsumeEffect> onConsumeEffects) {
    public Consumable {
        onConsumeEffects = List.copyOf(onConsumeEffects);
    }
}
