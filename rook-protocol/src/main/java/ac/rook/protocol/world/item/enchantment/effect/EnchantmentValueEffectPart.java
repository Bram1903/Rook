/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.enchantment.effect;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.definition.DefinitionParts;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class EnchantmentValueEffectPart {
    private final DefinitionParts parts;
    private final LevelBasedValuePart values;

    public EnchantmentValueEffectPart(DefinitionParts parts) {
        this.parts = parts;
        this.values = new LevelBasedValuePart(parts);
    }

    public @Nullable EnchantmentValueEffect read(@Nullable Tag tag) {
        if (!(tag instanceof CompoundTag compound)) {
            return null;
        }
        return switch (String.valueOf(parts.identifier(compound, "type"))) {
            case "minecraft:add" -> {
                LevelBasedValue value = values.read(compound.get("value"));
                yield value == null ? null : new EnchantmentValueEffect.AddValue(value);
            }
            case "minecraft:multiply" -> {
                LevelBasedValue factor = values.read(compound.get("factor"));
                yield factor == null ? null : new EnchantmentValueEffect.MultiplyValue(factor);
            }
            case "minecraft:set" -> {
                LevelBasedValue value = values.read(compound.get("value"));
                yield value == null ? null : new EnchantmentValueEffect.SetValue(value);
            }
            case "minecraft:remove_binomial" -> {
                LevelBasedValue chance = values.read(compound.get("chance"));
                yield chance == null ? null : new EnchantmentValueEffect.RemoveBinomial(chance);
            }
            case "minecraft:exponential" -> {
                LevelBasedValue base = values.read(compound.get("base"));
                LevelBasedValue exponent = values.read(compound.get("exponent"));
                yield base == null || exponent == null
                        ? null
                        : new EnchantmentValueEffect.ScaleExponentially(base, exponent);
            }
            case "minecraft:all_of" -> allOf(compound.list("effects"));
            default -> null;
        };
    }

    private @Nullable EnchantmentValueEffect allOf(@Nullable ListTag list) {
        if (list == null) {
            return null;
        }
        List<EnchantmentValueEffect> effects = new ArrayList<>(list.tags().size());
        for (Tag tag : list.tags()) {
            EnchantmentValueEffect effect = read(tag);
            if (effect == null) {
                return null;
            }
            effects.add(effect);
        }
        return new EnchantmentValueEffect.AllOf(effects);
    }
}
