/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.selection;

import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.protocol.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.function.IntSupplier;

// the item of one hotbar slot where the client may have any of several, one bit each
public final class HotbarItem implements SlotContents {

    private final InventoryMenu menu;
    private final IntSupplier slots;
    private final IntSupplier newest;

    public HotbarItem(InventoryMenu menu, IntSupplier slots, IntSupplier newest) {
        this.menu = menu;
        this.slots = slots;
        this.newest = newest;
    }

    @Override
    public int possibleCount() {
        int count = 0;
        for (int rest = slots.getAsInt(); rest != 0; rest = withoutFirst(rest)) {
            count += first(rest).possibleCount();
        }
        return count;
    }

    @Override
    public ItemStack possible(int index) {
        int left = index;
        for (int rest = slots.getAsInt(); rest != 0; rest = withoutFirst(rest)) {
            Slot slot = first(rest);
            if (left < slot.possibleCount()) {
                return slot.possible(left);
            }
            left -= slot.possibleCount();
        }
        throw new IndexOutOfBoundsException(index);
    }

    @Override
    public @Nullable ItemStack certain() {
        int possible = slots.getAsInt();
        return withoutFirst(possible) == 0 ? first(possible).certain() : null;
    }

    @Override
    public ItemStack newest() {
        return menu.hotbar(newest.getAsInt()).newest();
    }

    @Override
    public boolean newestConfirmed() {
        int slot = newest.getAsInt();
        return slots.getAsInt() == 1 << slot && menu.hotbar(slot).newestConfirmed();
    }

    @Override
    public long changes() {
        int slot = newest.getAsInt();
        return menu.hotbar(slot).changes() * InventoryIndex.HOTBAR_SIZE + slot;
    }

    @Override
    public int minCount() {
        int min = Integer.MAX_VALUE;
        for (int rest = slots.getAsInt(); rest != 0; rest = withoutFirst(rest)) {
            min = Math.min(min, first(rest).minCount());
        }
        return min;
    }

    @Override
    public boolean predicted() {
        for (int rest = slots.getAsInt(); rest != 0; rest = withoutFirst(rest)) {
            if (first(rest).predicted()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mayHoldOther() {
        for (int rest = slots.getAsInt(); rest != 0; rest = withoutFirst(rest)) {
            if (first(rest).mayHoldOther()) {
                return true;
            }
        }
        return false;
    }

    private Slot first(int slots) {
        return menu.hotbar(Integer.numberOfTrailingZeros(slots));
    }

    private static int withoutFirst(int slots) {
        return slots & slots - 1;
    }
}
