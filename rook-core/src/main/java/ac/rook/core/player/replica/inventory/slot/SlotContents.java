/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.slot;

import ac.rook.core.state.PossibleValues;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.combat.AttackRange;
import org.jspecify.annotations.Nullable;

public interface SlotContents extends PossibleValues<ItemStack> {

    @Nullable
    ItemStack certain();

    ItemStack newest();

    // whether no stack is on its way to the client
    boolean newestConfirmed();

    long changes();

    int minCount();

    boolean predicted();

    boolean mayHoldOther();

    default @Nullable ItemType type() {
        ItemType type = possible(0).type();
        return all((of, stack) -> stack.type().equals(of), type) ? type : null;
    }

    // LivingEntity.isHolding: TRUE where the stack is certainly the item, UNKNOWN where it may be
    default TriState isHolding(ItemType item) {
        return unlessPredicted(matches((of, stack) -> stack.type().equals(of), item));
    }

    default TriState has(DataComponentType<?> component) {
        int having = 0;
        for (int index = 0; index < possibleCount(); index++) {
            if (possible(index).has(component)) {
                having++;
            }
        }
        if (having == 0 && !mayHoldOther()) {
            return TriState.FALSE;
        }
        return having == possibleCount() && !predicted() ? TriState.TRUE : TriState.UNKNOWN;
    }

    // ItemStack.isEmpty, which a drop or a use may have left the stack
    default TriState isEmpty() {
        return predicted() && minCount() <= 0 ? TriState.UNKNOWN : matches(ItemStack::isEmpty);
    }

    private TriState unlessPredicted(TriState matches) {
        return matches.isTrue() && predicted() ? TriState.UNKNOWN : matches;
    }

    default @Nullable AttackRange attackRange(int index) {
        return possible(index).get(DataComponentType.ATTACK_RANGE);
    }

    default boolean nextDamageWillBreak(int index) {
        ItemStack stack = possible(index);
        Integer damage = stack.get(DataComponentType.DAMAGE);
        Integer maxDamage = stack.get(DataComponentType.MAX_DAMAGE);
        boolean damageable = damage != null && maxDamage != null && !stack.has(DataComponentType.UNBREAKABLE);
        return damageable && damage >= maxDamage - 1;
    }
}
