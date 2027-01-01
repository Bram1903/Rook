/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute.value;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// AttributeInstance keeps the modifiers of one operation in fastutil's open hash map, which this places and walks
public final class ModifierOrder {
    private static final int INITIAL_SIZE = 32;
    private static final float LOAD_FACTOR = 0.75F;
    private static final int PHI = 0x9E3779B9;

    public List<AttributeModifier> ordered(List<AttributeModifier> modifiers) {
        if (modifiers.size() < 2) {
            return modifiers;
        }
        @Nullable AttributeModifier[] slots = new AttributeModifier[INITIAL_SIZE];
        int size = 0;
        for (AttributeModifier modifier : modifiers) {
            place(slots, modifier);
            if (size++ >= maxFill(slots.length)) {
                slots = rehashed(slots, arraySize(size + 1));
            }
        }
        List<AttributeModifier> ordered = new ArrayList<>(size);
        for (int slot = slots.length - 1; slot >= 0; slot--) {
            AttributeModifier modifier = slots[slot];
            if (modifier != null) {
                ordered.add(modifier);
            }
        }
        return ordered;
    }

    private @Nullable AttributeModifier[] rehashed(@Nullable AttributeModifier[] slots, int size) {
        @Nullable AttributeModifier[] rehashed = new AttributeModifier[size];
        for (int slot = slots.length - 1; slot >= 0; slot--) {
            AttributeModifier modifier = slots[slot];
            if (modifier != null) {
                place(rehashed, modifier);
            }
        }
        return rehashed;
    }

    private void place(@Nullable AttributeModifier[] slots, AttributeModifier modifier) {
        int mask = slots.length - 1;
        int slot = mix(hash(modifier.id())) & mask;
        while (slots[slot] != null) {
            slot = (slot + 1) & mask;
        }
        slots[slot] = modifier;
    }

    // Identifier.hashCode
    private static int hash(Identifier id) {
        return 31 * id.namespace().hashCode() + id.path().hashCode();
    }

    private static int mix(int hash) {
        int mixed = hash * PHI;
        return mixed ^ (mixed >>> 16);
    }

    private static int maxFill(int size) {
        return Math.min((int) Math.ceil(size * LOAD_FACTOR), size - 1);
    }

    private static int arraySize(int expected) {
        return Math.max(2, Integer.highestOneBit((int) Math.ceil(expected / LOAD_FACTOR) - 1) << 1);
    }
}
