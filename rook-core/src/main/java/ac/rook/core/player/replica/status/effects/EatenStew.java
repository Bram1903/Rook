/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.effects;

import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.effect.SuspiciousStewEffects;

import java.util.ArrayList;
import java.util.List;

final class EatenStew {

    private final List<MobEffect> effects = new ArrayList<>();

    void add(SlotContents hand) {
        for (int index = 0; index < hand.possibleCount(); index++) {
            add(hand.possible(index));
        }
    }

    void add(ItemStack stack) {
        SuspiciousStewEffects stew = stack.get(DataComponentType.SUSPICIOUS_STEW_EFFECTS);
        if (stew == null) {
            return;
        }
        for (SuspiciousStewEffects.Entry entry : stew.effects()) {
            effects.add(entry.effect());
        }
    }

    boolean isEmpty() {
        return effects.isEmpty();
    }

    boolean hasEffect(MobEffect effect) {
        return effects.contains(effect);
    }
}
