/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.glide;

import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.equipment.Equippable;

import java.util.Objects;

public final class Glider {

    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.MAINHAND,
        EquipmentSlot.OFFHAND,
        EquipmentSlot.FEET,
        EquipmentSlot.LEGS,
        EquipmentSlot.CHEST,
        EquipmentSlot.HEAD,
        EquipmentSlot.BODY,
        EquipmentSlot.SADDLE
    };

    private final SlotContents[] equipment;

    public Glider(Inventory inventory) {
        InventoryMenu menu = inventory.menu();

        this.equipment = new SlotContents[] {
            inventory.selected(),
            inventory.offHand(),
            armor(menu, InventoryIndex.FEET),
            armor(menu, InventoryIndex.LEGS),
            armor(menu, InventoryIndex.CHEST),
            armor(menu, InventoryIndex.HEAD),
            menu.body(),
            menu.saddle()
        };
    }

    public TriState canGlideUsingEquipment() {
        TriState any = TriState.FALSE;
        for (int index = 0; index < SLOTS.length; index++) {
            TriState slot = canGlideUsing(equipment[index], SLOTS[index]);
            if (slot.isTrue()) {
                return TriState.TRUE;
            }
            any = any.or(slot);
        }
        return any;
    }

    private static SlotContents armor(InventoryMenu menu, int inventoryIndex) {
        return Objects.requireNonNull(menu.inventorySlot(inventoryIndex));
    }

    private static TriState canGlideUsing(SlotContents slot, EquipmentSlot equipmentSlot) {
        int gliding = 0;
        for (int index = 0; index < slot.possibleCount(); index++) {
            if (canGlideUsing(slot.possible(index), equipmentSlot) && !slot.nextDamageWillBreak(index)) {
                gliding++;
            }
        }
        if (gliding == 0) {
            return TriState.FALSE;
        }
        return gliding == slot.possibleCount() && !slot.predicted() ? TriState.TRUE : TriState.UNKNOWN;
    }

    private static boolean canGlideUsing(ItemStack stack, EquipmentSlot equipmentSlot) {
        Equippable equippable = stack.get(DataComponentType.EQUIPPABLE);
        return stack.has(DataComponentType.GLIDER) && equippable != null && equipmentSlot.equals(equippable.slot());
    }
}
