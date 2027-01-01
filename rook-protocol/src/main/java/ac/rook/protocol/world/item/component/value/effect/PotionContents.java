/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.effect;

import ac.rook.protocol.world.effect.Potion;
import org.jspecify.annotations.Nullable;

import java.util.List;

public record PotionContents(
        @Nullable Potion potion,
        @Nullable Integer customColor,
        List<MobEffectInstance> customEffects,
        @Nullable String customName) {
    public PotionContents {
        customEffects = List.copyOf(customEffects);
    }
}
