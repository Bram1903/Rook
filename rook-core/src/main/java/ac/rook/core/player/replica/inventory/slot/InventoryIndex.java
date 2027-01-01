/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.slot;

public final class InventoryIndex {

    public static final int HOTBAR_SIZE = 9; // Inventory.SELECTION_SIZE
    public static final int ITEMS_SIZE = 36; // Inventory.INVENTORY_SIZE, the hotbar with it
    public static final int FEET = 36;
    public static final int LEGS = 37;
    public static final int CHEST = 38;
    public static final int HEAD = 39;
    public static final int OFF_HAND = 40; // Inventory.SLOT_OFFHAND
    public static final int BODY = 41; // Inventory.SLOT_BODY_ARMOR
    public static final int SADDLE = 42; // Inventory.SLOT_SADDLE

    private InventoryIndex() {}

    public static boolean isHotbarSlot(int slot) {
        return slot >= 0 && slot < HOTBAR_SIZE;
    }
}
