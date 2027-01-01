/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click.stack;

import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record ClickedStack(Slot slot, List<ItemStack> stacks, boolean certain, boolean mayHoldOther) {

    // only a stack that was there can be moved, so what the client says of its components is never taken over
    public static ClickedStack of(Slot slot, HashedStack sent, MovedStacks moved, List<ItemStack> transferred) {
        if (sent.isEmpty()) {
            return new ClickedStack(slot, List.of(ItemStack.EMPTY), true, false);
        }
        MatchingStacks known = moved.matching(slot, sent, transferred);
        List<ItemStack> matching = known.matching();
        if (known.sameType().isEmpty()) {
            return new ClickedStack(slot, List.of(), false, false);
        }
        return matching.isEmpty() || known.sameType().size() > MovedStacks.MAX_DIFFERENT
                ? new ClickedStack(slot, known.sameType(), false, false)
                : new ClickedStack(slot, matching, matching.size() == 1, false);
    }

    public static ClickedStack moved(Slot slot, Slot from) {
        List<ItemStack> stacks = new ArrayList<>(from.possibleCount());
        for (int index = 0; index < from.possibleCount(); index++) {
            stacks.add(from.possible(index));
        }
        return new ClickedStack(slot, stacks, !from.predicted() && stacks.size() == 1, from.mayHoldOther());
    }

    // with more stacks than a menu holds, only the inventory the server sends again shows which one it is
    public boolean followed() {
        return stacks.size() <= MovedStacks.MAX_DIFFERENT;
    }

    // a stack of a type that none of the click's slots held came from none of them, and the server sends the slot
    public void apply() {
        if (!stacks.isEmpty()) {
            slot.setByClient(followed() ? stacks : stacks.subList(0, MovedStacks.MAX_DIFFERENT), certain);
        }
        if (mayHoldOther) {
            slot.predict();
        }
    }
}
