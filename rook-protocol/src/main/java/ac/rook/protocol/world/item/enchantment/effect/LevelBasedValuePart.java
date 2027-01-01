/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.enchantment.effect;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.NumericTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.definition.DefinitionParts;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

final class LevelBasedValuePart {
    private final DefinitionParts parts;

    LevelBasedValuePart(DefinitionParts parts) {
        this.parts = parts;
    }

    // LevelBasedValue.CODEC, a number alone or a value with its type
    @Nullable
    LevelBasedValue read(@Nullable Tag tag) {
        return switch (tag) {
            case NumericTag number -> new LevelBasedValue.Constant(parts.floatNumber(number));
            case CompoundTag compound -> typed(compound);
            case null, default -> null;
        };
    }

    private @Nullable LevelBasedValue typed(CompoundTag compound) {
        return switch (String.valueOf(parts.identifier(compound, "type"))) {
            case "minecraft:linear" -> {
                Float base = parts.floatNumber(compound, "base");
                Float perLevel = parts.floatNumber(compound, "per_level_above_first");
                yield base == null || perLevel == null ? null : new LevelBasedValue.Linear(base, perLevel);
            }
            case "minecraft:levels_squared" -> {
                Float added = parts.floatNumber(compound, "added");
                yield added == null ? null : new LevelBasedValue.LevelsSquared(added);
            }
            case "minecraft:clamped" -> {
                LevelBasedValue value = read(compound.get("value"));
                Float min = parts.floatNumber(compound, "min");
                Float max = parts.floatNumber(compound, "max");
                yield value == null || min == null || max == null || !(min < max)
                        ? null
                        : new LevelBasedValue.Clamped(value, min, max);
            }
            case "minecraft:fraction" -> {
                LevelBasedValue numerator = read(compound.get("numerator"));
                LevelBasedValue denominator = read(compound.get("denominator"));
                yield numerator == null || denominator == null
                        ? null
                        : new LevelBasedValue.Fraction(numerator, denominator);
            }
            case "minecraft:exponent" -> {
                LevelBasedValue base = read(compound.get("base"));
                LevelBasedValue power = read(compound.get("power"));
                yield base == null || power == null ? null : new LevelBasedValue.Exponent(base, power);
            }
            case "minecraft:lookup" -> {
                List<Float> values = numbers(compound.list("values"));
                LevelBasedValue fallback = read(compound.get("fallback"));
                yield values == null || fallback == null ? null : new LevelBasedValue.Lookup(values, fallback);
            }
            default -> null;
        };
    }

    private @Nullable List<Float> numbers(@Nullable ListTag list) {
        if (list == null) {
            return null;
        }
        List<Float> numbers = new ArrayList<>(list.tags().size());
        for (Tag tag : list.tags()) {
            if (!(tag instanceof NumericTag number)) {
                return null;
            }
            numbers.add(parts.floatNumber(number));
        }
        return numbers;
    }
}
