/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute.value;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;
import ac.rook.protocol.world.entity.attribute.AttributeModifier.Operation;
import ac.rook.protocol.world.entity.attribute.RangedAttribute;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AttributeCalculation {
    private static final ModifierOrder ORDER = new ModifierOrder();

    public double value(double base, List<AttributeModifier> modifiers, RangedAttribute range) {
        requireDistinct(modifiers);
        double sum = base;
        for (AttributeModifier modifier : ordered(modifiers, Operation.ADD_VALUE)) {
            sum += modifier.amount();
        }
        double value = sum;
        for (AttributeModifier modifier : ordered(modifiers, Operation.ADD_MULTIPLIED_BASE)) {
            value += sum * modifier.amount();
        }
        for (AttributeModifier modifier : ordered(modifiers, Operation.ADD_MULTIPLIED_TOTAL)) {
            value *= 1.0 + modifier.amount();
        }
        if (Double.isNaN(value)) {
            return range.minValue();
        }
        if (value < range.minValue()) {
            return range.minValue();
        }
        return value > range.maxValue() ? range.maxValue() : value;
    }

    private List<AttributeModifier> ordered(List<AttributeModifier> modifiers, Operation operation) {
        List<AttributeModifier> ofOperation = new ArrayList<>();
        for (AttributeModifier modifier : modifiers) {
            if (modifier.operation() == operation) {
                ofOperation.add(modifier);
            }
        }
        return ORDER.ordered(ofOperation);
    }

    private void requireDistinct(List<AttributeModifier> modifiers) {
        Set<Identifier> seen = new HashSet<>();
        for (AttributeModifier modifier : modifiers) {
            if (!seen.add(modifier.id())) {
                throw new IllegalArgumentException("Duplicate modifier id " + modifier.id());
            }
        }
    }
}
