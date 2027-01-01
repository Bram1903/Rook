/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.enchantment;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.definition.DefinitionContext;
import ac.rook.protocol.registry.definition.DefinitionParts;
import ac.rook.protocol.registry.definition.read.DefinitionReader;
import ac.rook.protocol.world.item.enchantment.effect.EnchantmentValueEffect;
import ac.rook.protocol.world.item.enchantment.effect.EnchantmentValueEffectPart;
import org.jspecify.annotations.Nullable;

public final class EnchantmentReader implements DefinitionReader<EnchantmentDefinition> {
    private static final String EFFECTS = "effects";
    private static final String TRIDENT_SPIN_ATTACK_STRENGTH = "minecraft:trident_spin_attack_strength";

    private static final EnchantmentDefinition NO_STRENGTH = new EnchantmentDefinition(null);

    private final EnchantmentValueEffectPart valueEffects;

    public EnchantmentReader(DefinitionParts parts) {
        this.valueEffects = new EnchantmentValueEffectPart(parts);
    }

    @Override
    public @Nullable EnchantmentDefinition read(Tag data, DefinitionContext context) {
        if (!(data instanceof CompoundTag compound)) {
            return null;
        }
        if (!compound.contains(EFFECTS)) {
            return NO_STRENGTH;
        }
        if (!(compound.get(EFFECTS) instanceof CompoundTag effects)) {
            return null;
        }
        if (!effects.contains(TRIDENT_SPIN_ATTACK_STRENGTH)) {
            return NO_STRENGTH;
        }
        EnchantmentValueEffect strength = valueEffects.read(effects.get(TRIDENT_SPIN_ATTACK_STRENGTH));
        return strength == null ? null : new EnchantmentDefinition(strength);
    }
}
