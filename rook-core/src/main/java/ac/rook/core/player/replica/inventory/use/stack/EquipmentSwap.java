/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use.stack;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.equipment.Equippable;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// Equippable.swapWithEquipmentSlot. A stack of more than one stays in the hand, and Inventory.add puts what the slot
// had in the first empty one
final class EquipmentSwap {

    private final RookPlayer player;
    private final InventoryMenu menu;
    private final boolean bodyUsable;
    private final List<ItemStack> toEquipment = new ArrayList<>();
    private final List<Slot> equipment = new ArrayList<>();
    private final List<ItemStack> toHand = new ArrayList<>();
    private boolean toInventory;

    EquipmentSwap(RookPlayer player) {
        this.player = player;
        this.menu = player.inventory().menu();
        this.bodyUsable = player.user().protocol().isAtLeast(Release.V1_21_5);
    }

    void use(Slot hand) {
        findSwaps(hand);
        for (int index = 0; index < equipment.size(); index++) {
            equipment.get(index).addPossible(toEquipment.get(index));
        }
        for (ItemStack worn : toHand) {
            hand.addPossible(worn);
        }
        if (toInventory) {
            addToInventory();
        }
    }

    private void findSwaps(Slot hand) {
        toEquipment.clear();
        equipment.clear();
        toHand.clear();
        toInventory = false;
        for (int index = 0; index < hand.possibleCount(); index++) {
            ItemStack stack = hand.possible(index);
            Slot slot = slotFor(stack);
            if (slot != null && slot != hand && !certainlyNotSwapped(slot, stack)) {
                toEquipment.add(stack.withCount(1));
                equipment.add(slot);
                toInventory |= stack.count() > 1;
            }
        }
        for (Slot slot : equipment) {
            for (int index = 0; index < slot.possibleCount(); index++) {
                toHand.add(slot.possible(index));
            }
        }
    }

    private @Nullable Slot slotFor(ItemStack stack) {
        Equippable equippable = stack.get(DataComponentType.EQUIPPABLE);
        boolean swaps = equippable != null && equippable.swappable() && !stack.has(DataComponentType.CONSUMABLE);
        return swaps ? slot(equippable.slot()) : null;
    }

    private void addToInventory() {
        Slot empty = firstEmpty();
        if (empty == null) {
            return;
        }
        for (ItemStack worn : toHand) {
            if (!worn.isEmpty()) {
                empty.addPossible(worn);
            }
        }
    }

    private boolean certainlyNotSwapped(Slot slot, ItemStack stack) {
        boolean mayBeCreative = player.mayBeCreative();
        return !slot.mayHoldOther()
                && slot.all(
                        worn -> worn.isSameItemSameComponents(stack) || !mayBeCreative && InventoryMenu.isBound(worn));
    }

    // Inventory.getFreeSlot: the first of the items that may be empty
    private @Nullable Slot firstEmpty() {
        for (int index = 0; index < InventoryIndex.ITEMS_SIZE; index++) {
            Slot slot = menu.inventorySlot(index);
            for (int stack = 0; slot != null && stack < slot.possibleCount(); stack++) {
                if (slot.possible(stack).isEmpty()) {
                    return slot;
                }
            }
        }
        return null;
    }

    // Player.canUseSlot: every slot from 1.21.5, and all but the body through 1.21.4
    private @Nullable Slot slot(EquipmentSlot equipment) {
        return EquipmentSlot.BODY.equals(equipment) && !bodyUsable ? null : menu.equipment(equipment);
    }
}
