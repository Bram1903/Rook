/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.inventory.menu.Menus;
import ac.rook.core.player.replica.inventory.menu.OpenMenu;
import ac.rook.core.player.replica.inventory.selection.HotbarItem;
import ac.rook.core.player.replica.inventory.selection.SelectedSlot;
import ac.rook.core.player.replica.inventory.slot.ContainerSlots;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.core.state.TriState;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

public final class Inventory {

    @Getter
    private final InventoryMenu menu;

    @Getter
    private final Menus menus;

    @Getter
    private final SelectedSlot selectedSlot;

    private final HotbarItem selected;
    private final HotbarItem picked;

    @Getter
    private final UsingItem usingItem;

    @Getter
    private final ItemCooldowns cooldowns;

    public Inventory(Transactions transactions, GameData data) {
        this.menu = new InventoryMenu(transactions, data);
        this.menus = new Menus(transactions);
        this.selectedSlot = new SelectedSlot(transactions);
        this.selected = new HotbarItem(menu, selectedSlot::slots, selectedSlot::newest);
        this.picked = new HotbarItem(menu, selectedSlot::clickSlots, selectedSlot::newest);
        this.usingItem = new UsingItem(transactions, selected, menu.offHand());
        this.cooldowns = new ItemCooldowns(transactions);
    }

    // Inventory.getSelectedItem
    public SlotContents selected() {
        return selected;
    }

    public SlotContents picked() {
        return picked;
    }

    public TriState selectedPierces() {
        return selected.has(DataComponentType.PIERCING_WEAPON);
    }

    public TriState hotbarHas(DataComponentType<?> component) {
        TriState has = menu.hotbar(0).has(component);
        for (int slot = 1; slot < InventoryIndex.HOTBAR_SIZE; slot++) {
            has = has.or(menu.hotbar(slot).has(component));
        }
        return has;
    }

    public SlotContents offHand() {
        return menu.offHand();
    }

    public SlotContents itemInHand(InteractionHand hand) {
        return InteractionHand.OFF_HAND.equals(hand) ? menu.offHand() : selected;
    }

    public TriState isHolding(ItemType item) {
        return selected.isHolding(item).or(menu.offHand().isHolding(item));
    }

    public TriState canHold(ItemType item) {
        TriState holding = isHolding(item);
        for (int slot = 0; slot < InventoryIndex.HOTBAR_SIZE && holding.isFalse(); slot++) {
            if (menu.hotbar(slot).isHolding(item).canBeTrue()) {
                holding = TriState.UNKNOWN;
            }
        }
        return holding;
    }

    public @Nullable SlotContents slot(int containerId, int number) {
        if (containerId == InventoryMenu.CONTAINER_ID) {
            return menu.slot(number);
        }
        OpenMenu open = menus.menu(containerId);
        return open == null ? null : open.slot(number);
    }

    public TriState hasSlot(int containerId, int number) {
        ContainerSlots slots = containerId == InventoryMenu.CONTAINER_ID ? menu : menus.menu(containerId);
        if (slots == null || slots.size() == 0) {
            return TriState.UNKNOWN;
        }
        return TriState.of(number >= 0 && number < slots.size());
    }

    public @Nullable SlotContents carried(int containerId) {
        if (containerId == InventoryMenu.CONTAINER_ID) {
            return menu.carried();
        }
        OpenMenu open = menus.menu(containerId);
        return open == null ? null : open.carried();
    }

    void tickEnd() {
        menus.tickEnd();
        selectedSlot.tickEnd();
    }
}
