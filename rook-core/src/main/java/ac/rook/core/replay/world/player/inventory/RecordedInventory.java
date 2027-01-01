/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.player.inventory;

import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.inventory.MenuLayout;
import ac.rook.protocol.world.item.ItemStack;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class RecordedInventory {

    private final MenuLayout inventoryMenu;
    private final List<RecordedItem> slots;

    @Getter
    private RecordedItem carried = RecordedItem.UNKNOWN;

    @Getter
    private int selected;

    private OpenContainer container = OpenContainer.none();

    public RecordedInventory(MenuLayout inventoryMenu) {
        this.inventoryMenu = inventoryMenu;
        this.slots = new ArrayList<>(Collections.nCopies(inventoryMenu.size(), RecordedItem.UNKNOWN));
    }

    public Map<EquipmentSlot, ItemStack> equipment() {
        return Map.of(
                EquipmentSlot.MAINHAND, mainHand(),
                EquipmentSlot.OFFHAND, stack(InventoryIndex.OFF_HAND),
                EquipmentSlot.HEAD, stack(InventoryIndex.HEAD),
                EquipmentSlot.CHEST, stack(InventoryIndex.CHEST),
                EquipmentSlot.LEGS, stack(InventoryIndex.LEGS),
                EquipmentSlot.FEET, stack(InventoryIndex.FEET));
    }

    // by InventoryIndex
    public RecordedItem slot(int inventoryIndex) {
        return slots.get(inventoryMenu.menuSlot(inventoryIndex));
    }

    public ItemStack item(InteractionHand hand) {
        return InteractionHand.OFF_HAND.equals(hand) ? stack(InventoryIndex.OFF_HAND) : mainHand();
    }

    public ItemStack mainHand() {
        return stack(selected);
    }

    public void clear() {
        Collections.fill(slots, RecordedItem.UNKNOWN);
        carried = RecordedItem.UNKNOWN;
        selected = 0;
        container = OpenContainer.none();
    }

    public RecordedInventory copy() {
        RecordedInventory copy = new RecordedInventory(inventoryMenu);
        Collections.copy(copy.slots, slots);
        copy.carried = carried;
        copy.selected = selected;
        copy.container = container.copy();
        return copy;
    }

    boolean hasMenu(int menuId) {
        return menuId == InventoryMenu.CONTAINER_ID || menuId == container.id();
    }

    List<RecordedItem> all() {
        List<RecordedItem> all = new ArrayList<>(1 + slots.size() + container.size());
        all.add(carried);
        all.addAll(slots);
        all.addAll(container.items());
        return all;
    }

    RecordedItem containerSlot(int number) {
        if (number < 0) {
            return RecordedItem.NONE;
        }
        if (number < container.size()) {
            return container.items().get(number);
        }
        int slot = inventoryNumber(number);
        return slot < slots.size() ? slots.get(slot) : RecordedItem.NONE;
    }

    void content(int menuId, List<ItemStack> items) {
        if (menuId != InventoryMenu.CONTAINER_ID) {
            container = OpenContainer.ofSize(menuId, Math.max(0, items.size() - InventoryIndex.ITEMS_SIZE));
        }
        for (int number = 0; number < items.size(); number++) {
            menuSlot(menuId, number, RecordedItem.whole(items.get(number)));
        }
    }

    void menuSlot(int menuId, int number, RecordedItem item) {
        if (menuId == InventoryMenu.CONTAINER_ID) {
            slot(number, item);
        } else if (menuId == container.id() && number >= container.size()) {
            slot(inventoryNumber(number), item);
        } else if (menuId == container.id() && number >= 0) {
            container.items().set(number, item);
        }
    }

    void slot(int number, RecordedItem item) {
        if (number >= 0 && number < slots.size()) {
            slots.set(number, item);
        }
    }

    void inventorySlot(int inventoryIndex, RecordedItem item) {
        slot(inventoryMenu.menuSlot(inventoryIndex), item);
    }

    void carried(RecordedItem item) {
        carried = item;
    }

    void select(int hotbarSlot) {
        if (hotbarSlot >= 0 && hotbarSlot < InventoryIndex.HOTBAR_SIZE) {
            selected = hotbarSlot;
        }
    }

    void dropOne() {
        inventorySlot(selected, slot(selected).withoutOne());
    }

    void dropAll() {
        inventorySlot(selected, RecordedItem.NONE);
    }

    private ItemStack stack(int inventoryIndex) {
        return slot(inventoryIndex).stack();
    }

    // AbstractContainerMenu.addStandardInventorySlots, in the order the inventory menu has them
    private int inventoryNumber(int number) {
        return number - container.size() + inventoryMenu.menuSlot(InventoryIndex.HOTBAR_SIZE);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RecordedInventory inventory
                && inventory.selected == selected
                && inventory.carried.equals(carried)
                && inventory.container.equals(container)
                && inventory.slots.equals(slots);
    }

    @Override
    public int hashCode() {
        return Objects.hash(selected, carried, container, slots);
    }
}
