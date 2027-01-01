/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.menu;

import ac.rook.core.player.replica.inventory.selection.SelectedSlot;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEquipment;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetContent;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetSlot;
import ac.rook.protocol.packet.play.clientbound.inventory.SetCursorItem;
import ac.rook.protocol.packet.play.clientbound.inventory.SetHeldSlot;
import ac.rook.protocol.packet.play.clientbound.inventory.SetPlayerInventory;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class SlotUpdateTracker {

    private final Menus menus;
    private final InventoryMenu inventory;
    private final SelectedSlot selectedSlot;

    public SlotUpdateTracker(Menus menus, InventoryMenu inventory, SelectedSlot selectedSlot) {
        this.menus = menus;
        this.inventory = inventory;
        this.selectedSlot = selectedSlot;
    }

    // handleContainerSetSlot: container id 0 is the player's own menu whatever is open
    public void containerSetSlot(ContainerSetSlot packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        if (packet.containerId() != InventoryMenu.CONTAINER_ID) {
            OpenMenu menu = open(packet.containerId());
            if (menu != null) {
                menu.stateId().sent(packet.stateId());
                menu.set(packet.slot(), packet.item());
            }
            return;
        }
        inventory.stateId().sent(packet.stateId());
        setOwn(packet.slot(), packet.item());
    }

    // handleContainerContent: AbstractContainerMenu.initializeContents sets each slot sent and the carried item
    public void containerSetContent(ContainerSetContent packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        List<ItemStack> items = packet.items();
        if (packet.containerId() == InventoryMenu.CONTAINER_ID) {
            inventory.stateId().sent(packet.stateId());
            for (int number = 0; number < Math.min(items.size(), inventory.size()); number++) {
                setOwn(number, items.get(number));
            }
            inventory.carried().set(packet.carriedItem());
            return;
        }
        OpenMenu menu = open(packet.containerId());
        if (menu == null) {
            return;
        }
        menu.stateId().sent(packet.stateId());
        menu.createSlots(items.size());
        for (int number = 0; number < Math.min(items.size(), menu.size()); number++) {
            menu.set(number, items.get(number));
        }
        menu.carried().set(packet.carriedItem());
    }

    private void setOwn(int number, ItemStack item) {
        Slot slot = inventory.slot(number);
        if (slot != null) {
            slot.set(item);
            inventory.stateId().written(number, slot);
        }
    }

    // handleSetCursorItem sets the carried item of the menu the client has open
    public void setCursorItem(SetCursorItem packet, AfterContext context) {
        if (!context.cancelled()) {
            OpenMenu menu = menus.newest();
            (menu == null ? inventory.carried() : menu.carried()).set(packet.item());
        }
    }

    // handleSetPlayerInventory: Inventory.setItem by the inventory's own index
    public void setPlayerInventory(SetPlayerInventory packet, AfterContext context) {
        Slot slot = inventory.inventorySlot(packet.slot());
        if (!context.cancelled() && slot != null) {
            slot.set(packet.item());
        }
    }

    // handleSetEquipment: LivingEntity.setItemSlot, where the main hand is the slot the client has selected by then
    public void setEquipment(SetEquipment packet) {
        for (EquipmentSlot equipment : packet.slots()) {
            ItemStack item = packet.item(equipment);
            Slot slot = inventory.equipment(equipment);
            if (item != null && slot != null) {
                slot.set(item);
            } else if (item != null && EquipmentSlot.MAINHAND.equals(equipment)) {
                setSelected(item);
            }
        }
    }

    private void setSelected(ItemStack item) {
        for (int index = 0; index < InventoryIndex.HOTBAR_SIZE; index++) {
            int selected = index;
            inventory
                    .hotbar(index)
                    .setIf(() -> selectedSlot.state().is(selected).canBeTrue(), item);
        }
    }

    // ClientPacketListener.handleSetHeldSlot takes a hotbar slot only
    public void setSelectedSlot(SetHeldSlot packet, AfterContext context) {
        if (!context.cancelled() && InventoryIndex.isHotbarSlot(packet.slot())) {
            selectedSlot.select(packet.slot());
        }
    }

    // handleLogin and handleRespawn make a new LocalPlayer, whose Inventory is empty with its first slot selected
    public void newPlayer() {
        for (int number = 0; number < inventory.size(); number++) {
            inventory.slot(number).set(ItemStack.EMPTY);
        }
        inventory.carried().set(ItemStack.EMPTY);
        inventory.body().set(ItemStack.EMPTY);
        inventory.saddle().set(ItemStack.EMPTY);
        selectedSlot.select(0);
    }

    private @Nullable OpenMenu open(int containerId) {
        OpenMenu menu = menus.newest();
        return menu != null && menu.containerId() == containerId ? menu : null;
    }
}
