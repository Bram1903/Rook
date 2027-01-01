/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.pick;

import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.combat.AttackRange;
import org.jspecify.annotations.Nullable;

// ProjectileUtil.getHitEntitiesAlong passes every entity nearer than the least range of the item
final class MinRange {

    private MinRange() {}

    static double of(Inventory inventory) {
        double min = of(inventory.picked());
        UsingItem usingItem = inventory.usingItem();
        return usingItem.mayPickInUse() ? Math.max(min, of(usingItem.usedRange())) : min;
    }

    static boolean mayApply(Inventory inventory) {
        UsingItem usingItem = inventory.usingItem();
        return usingItem.mayPickInUse() && usingItem.usedRange() != null
                || inventory.picked().has(DataComponentType.ATTACK_RANGE).canBeTrue();
    }

    private static double of(SlotContents picked) {
        double min = 0.0;
        for (int index = 0; index < picked.possibleCount(); index++) {
            min = Math.max(min, of(picked.attackRange(index)));
        }
        return min;
    }

    private static double of(@Nullable AttackRange range) {
        return range == null ? 0.0 : Math.max(range.minReach(), range.minCreativeReach());
    }
}
