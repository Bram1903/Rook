/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.inventory;

import java.util.Arrays;

public final class MenuLayout {
    private static final int NONE = -1;

    private final int[] inventoryIndexBySlot;
    private final int[] slotByInventoryIndex;

    public MenuLayout(int[] inventoryIndexBySlot) {
        int highest = NONE;
        for (int index : inventoryIndexBySlot) {
            highest = Math.max(highest, index);
        }

        this.inventoryIndexBySlot = inventoryIndexBySlot.clone();
        this.slotByInventoryIndex = new int[highest + 1];

        Arrays.fill(slotByInventoryIndex, NONE);
        for (int slot = 0; slot < inventoryIndexBySlot.length; slot++) {
            int index = inventoryIndexBySlot[slot];
            if (index < NONE) {
                throw new IllegalArgumentException(
                        "Expected an inventory index of -1 or more for slot " + slot + " but got " + index);
            }
            if (index == NONE) {
                continue;
            }
            if (slotByInventoryIndex[index] != NONE) {
                throw new IllegalArgumentException("Duplicate inventory index " + index);
            }
            slotByInventoryIndex[index] = slot;
        }
    }

    public int size() {
        return inventoryIndexBySlot.length;
    }

    public int inventoryIndex(int menuSlot) {
        return menuSlot >= 0 && menuSlot < inventoryIndexBySlot.length ? inventoryIndexBySlot[menuSlot] : NONE;
    }

    public int menuSlot(int inventoryIndex) {
        return inventoryIndex >= 0 && inventoryIndex < slotByInventoryIndex.length
                ? slotByInventoryIndex[inventoryIndex]
                : NONE;
    }
}
