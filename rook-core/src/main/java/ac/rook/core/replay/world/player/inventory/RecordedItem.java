/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.player.inventory;

import ac.rook.protocol.world.item.ItemStack;

// what a slot has. An item that is not whole has only its type and count, or nothing where it is empty
public record RecordedItem(ItemStack stack, boolean whole) {

    public static final RecordedItem NONE = whole(ItemStack.EMPTY);
    static final RecordedItem UNKNOWN = new RecordedItem(ItemStack.EMPTY, false);

    static RecordedItem whole(ItemStack stack) {
        return new RecordedItem(stack, true);
    }

    RecordedItem withoutOne() {
        return stack.count() > 1 ? new RecordedItem(stack.withCount(stack.count() - 1), whole) : NONE;
    }
}
