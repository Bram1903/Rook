/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.enchantment.effect;

import java.util.List;

public sealed interface EnchantmentValueEffect {
    record AddValue(LevelBasedValue value) implements EnchantmentValueEffect {}

    record MultiplyValue(LevelBasedValue factor) implements EnchantmentValueEffect {}

    record SetValue(LevelBasedValue value) implements EnchantmentValueEffect {}

    record RemoveBinomial(LevelBasedValue chance) implements EnchantmentValueEffect {}

    record ScaleExponentially(LevelBasedValue base, LevelBasedValue exponent) implements EnchantmentValueEffect {}

    record AllOf(List<EnchantmentValueEffect> effects) implements EnchantmentValueEffect {
        public AllOf {
            effects = List.copyOf(effects);
        }
    }
}
