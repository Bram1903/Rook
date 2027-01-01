/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.enchantment;

import ac.rook.protocol.world.item.enchantment.effect.EnchantmentValueEffect;
import org.jspecify.annotations.Nullable;

// the one effect of an enchantment that moves the client by itself
public record EnchantmentDefinition(@Nullable EnchantmentValueEffect tridentSpinAttackStrength) {}
